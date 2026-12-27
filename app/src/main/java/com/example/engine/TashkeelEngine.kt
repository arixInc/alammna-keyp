package com.example.engine

import android.content.Context
import java.io.InputStream
import java.text.Normalizer

/**
 * Pure-Kotlin, zero-network, HarfBuzz-compatible OpenType GSUB shaper for TashkeelKitab.ttf.
 *
 * Parses `cmap`, `post`, `GDEF`, and `GSUB` directly from the font file, computes Arabic
 * joining forms (`init`, `medi`, `fina`), executes GSUB lookups (`ccmp`, `init/medi/fina`,
 * `rlig`, `calt` including Type 1/2/4/6/7 and GDEF MarkGlyphSets), and converts the resulting
 * Glyph IDs back into real NFC Unicode text with diacritics (`\u064B-\u0652`, `\u0670`).
 */
class TashkeelEngine(fontBytes: ByteArray) {

  private data class GlyphEntry(
    var gid: Int,
    val mask: Int,
    val cluster: Int,
  )

  private val data: ByteArray = fontBytes
  private val numGlyphs: Int
  private val glyphUnicodeStrings: Array<String>
  private val cmap: Map<Int, Int>

  // GDEF offsets
  private val gdefClassDefOffset: Int
  private val gdefMarkAttachOffset: Int
  private val markSetOffsets: IntArray

  // GSUB offsets
  private val lookupListBase: Int
  private val lookupOffsets: IntArray

  // Feature lookup stages (arab dflt)
  private val ccmpLookups: IntArray
  private val finaLookups: IntArray
  private val mediLookups: IntArray
  private val initLookups: IntArray
  private val rligLookups: IntArray
  private val caltLookups: IntArray

  init {
    val tables = parseTableDirectory(data)
    val maxpOff = tables["maxp"] ?: error("Missing maxp table")
    numGlyphs = u16(maxpOff + 4)

    val postOff = tables["post"] ?: error("Missing post table")
    val postLen = tablesLength(data, "post")
    val glyphNames = parsePostNames(postOff, postLen, numGlyphs)

    val cmapOff = tables["cmap"] ?: error("Missing cmap table")
    val (forwardCmap, reverseCmap) = parseCmapFormat4(cmapOff)
    cmap = forwardCmap

    glyphUnicodeStrings = Array(numGlyphs) { gid ->
      decodeGlyphToUnicode(glyphNames[gid], reverseCmap[gid])
    }

    val gdefOff = tables["GDEF"] ?: error("Missing GDEF table")
    val gdefVer = u32(gdefOff)
    val gclassRel = u16(gdefOff + 4)
    val markAttachRel = u16(gdefOff + 10)
    val markSetsRel = if (gdefVer >= 0x00010002L) u16(gdefOff + 12) else 0
    gdefClassDefOffset = if (gclassRel != 0) gdefOff + gclassRel else 0
    gdefMarkAttachOffset = if (markAttachRel != 0) gdefOff + markAttachRel else 0
    markSetOffsets =
      if (markSetsRel != 0) {
        val msBase = gdefOff + markSetsRel
        val count = u16(msBase + 2)
        IntArray(count) { i -> msBase + u32(msBase + 4 + 4 * i).toInt() }
      } else {
        IntArray(0)
      }

    val gsubOff = tables["GSUB"] ?: error("Missing GSUB table")
    val scriptBase = gsubOff + u16(gsubOff + 4)
    val featureBase = gsubOff + u16(gsubOff + 6)
    lookupListBase = gsubOff + u16(gsubOff + 8)

    val lookupCount = u16(lookupListBase)
    lookupOffsets = IntArray(lookupCount) { i -> lookupListBase + u16(lookupListBase + 2 + 2 * i) }

    val arabFeatureIndices = findArabDefaultFeatures(scriptBase)
    val lookupsByTag = HashMap<String, MutableList<Int>>()
    for (fi in arabFeatureIndices) {
      val tag = asciiTag(featureBase + 2 + 6 * fi)
      val fAbs = featureBase + u16(featureBase + 6 + 6 * fi)
      val lCount = u16(fAbs + 2)
      val list = lookupsByTag.getOrPut(tag) { ArrayList() }
      for (j in 0 until lCount) {
        list.add(u16(fAbs + 4 + 2 * j))
      }
    }

    ccmpLookups = (lookupsByTag["ccmp"] ?: emptyList()).distinct().sorted().toIntArray()
    finaLookups = (lookupsByTag["fina"] ?: emptyList()).distinct().sorted().toIntArray()
    mediLookups = (lookupsByTag["medi"] ?: emptyList()).distinct().sorted().toIntArray()
    initLookups = (lookupsByTag["init"] ?: emptyList()).distinct().sorted().toIntArray()
    rligLookups = (lookupsByTag["rlig"] ?: emptyList()).distinct().sorted().toIntArray()
    caltLookups = (lookupsByTag["calt"] ?: emptyList()).distinct().sorted().toIntArray()
  }

  /**
   * Applies contextual Tashkeel to the full [text] and returns NFC Unicode text with diacritics.
   */
  fun tashkeelSentence(text: String): String {
    if (text.isEmpty()) return ""
    val shaped = shapeSentenceRaw(text)
    return TashkeelPhraseCorrector.correctSentence(text, shaped)
  }

  private fun shapeSentenceRaw(text: String): String {
    if (text.isEmpty()) return ""
    val n = text.length
    val joiningTypes = IntArray(n) { i -> arabicJoiningType(text[i]) }
    val masks = IntArray(n)
    var prevJoinable = false
    for (i in 0 until n) {
      val t = joiningTypes[i]
      if (t == JOIN_T) continue
      var nextType = JOIN_U
      for (k in (i + 1) until n) {
        if (joiningTypes[k] != JOIN_T) {
          nextType = joiningTypes[k]
          break
        }
      }
      val joinsPrev = prevJoinable && (t == JOIN_R || t == JOIN_D || t == JOIN_C)
      val joinsNext = (t == JOIN_D || t == JOIN_C) && (nextType == JOIN_R || nextType == JOIN_D || nextType == JOIN_C)
      masks[i] =
        when {
          joinsPrev && joinsNext -> MASK_MEDI
          joinsPrev -> MASK_FINA
          joinsNext -> MASK_INIT
          else -> 0
        }
      prevJoinable = (t == JOIN_D || t == JOIN_C)
    }

    val buf = ArrayList<GlyphEntry>(n * 2)
    for (i in 0 until n) {
      val cp = text[i].code
      val gid = cmap[cp] ?: 0
      buf.add(GlyphEntry(gid = gid, mask = masks[i], cluster = i))
    }

    for (lidx in ccmpLookups) applyLookupPass(lidx, buf, 0)
    for (lidx in finaLookups) applyLookupPass(lidx, buf, MASK_FINA)
    for (lidx in mediLookups) applyLookupPass(lidx, buf, MASK_MEDI)
    for (lidx in initLookups) applyLookupPass(lidx, buf, MASK_INIT)
    for (lidx in rligLookups) applyLookupPass(lidx, buf, 0)
    for (lidx in caltLookups) applyLookupPass(lidx, buf, 0)

    val sb = StringBuilder(buf.size * 2)
    for (entry in buf) {
      val gid = entry.gid
      if (gid == 0 && entry.cluster in text.indices) {
        sb.append(text[entry.cluster])
      } else {
        val mapped = if (gid in glyphUnicodeStrings.indices) glyphUnicodeStrings[gid] else ""
        if (mapped.isNotEmpty()) {
          sb.append(mapped)
        } else if (entry.cluster in text.indices) {
          sb.append(text[entry.cluster])
        }
      }
    }
    return Normalizer.normalize(sb.toString(), Normalizer.Form.NFC)
  }

  /**
   * Context-aware Tashkeel for the [currentWord] given up to 3 preceding words in [contextWords].
   * Only returns the diacritized version of [currentWord], keeping preceding text untouched.
   */
  fun tashkeelWordWithContext(contextWords: String, currentWord: String): String {
    if (currentWord.isEmpty()) return ""
    val plainWord = TashkeelTextUtils.stripDiacritics(currentWord)
    if (plainWord.isEmpty()) return currentWord

    val cleanContext = contextWords.trim()
    if (cleanContext.isEmpty()) {
      val raw = shapeSentenceRaw(plainWord)
      return TashkeelPhraseCorrector.correctWordWithContext("", plainWord, raw)
    }

    val combined = "$cleanContext $plainWord"
    val shapedCombined = shapeSentenceRaw(combined)
    val lastSpace = shapedCombined.lastIndexOf(' ')
    val shapedWord =
      if (lastSpace >= 0 && lastSpace + 1 < shapedCombined.length) {
        shapedCombined.substring(lastSpace + 1)
      } else {
        shapeSentenceRaw(plainWord)
      }
    return TashkeelPhraseCorrector.correctWordWithContext(cleanContext, plainWord, shapedWord)
  }

  private fun applyLookupPass(lookupIndex: Int, buf: ArrayList<GlyphEntry>, requiredMask: Int) {
    var i = 0
    while (i < buf.size) {
      if (requiredMask != 0 && (buf[i].mask and requiredMask) == 0) {
        i++
        continue
      }
      val nextPos = applyLookupAt(lookupIndex, buf, i)
      i = if (nextPos >= 0) nextPos else i + 1
    }
  }

  private fun applyLookupAt(lookupIndex: Int, buf: ArrayList<GlyphEntry>, pos: Int): Int {
    if (lookupIndex !in lookupOffsets.indices || pos !in buf.indices) return -1
    val lAbs = lookupOffsets[lookupIndex]
    val lType = u16(lAbs)
    val lFlag = u16(lAbs + 2)
    val subCount = u16(lAbs + 4)
    val markSetIdx = if ((lFlag and 0x0010) != 0) u16(lAbs + 6 + 2 * subCount) else -1

    if (shouldSkip(buf[pos].gid, lFlag, markSetIdx)) return -1

    for (j in 0 until subCount) {
      val sAbs = lAbs + u16(lAbs + 6 + 2 * j)
      val nextPos = applySubtable(lType, sAbs, buf, pos, lFlag, markSetIdx)
      if (nextPos >= 0) return nextPos
    }
    return -1
  }

  private fun applySubtable(
    origType: Int,
    origSubAbs: Int,
    buf: ArrayList<GlyphEntry>,
    pos: Int,
    lFlag: Int,
    markSetIdx: Int,
  ): Int {
    val lType: Int
    val sAbs: Int
    if (origType == 7) {
      lType = u16(origSubAbs + 2)
      sAbs = origSubAbs + u32(origSubAbs + 4).toInt()
    } else {
      lType = origType
      sAbs = origSubAbs
    }

    val gid = buf[pos].gid
    return when (lType) {
      1 -> {
        val fmt = u16(sAbs)
        val covIdx = coverageIndex(sAbs + u16(sAbs + 2), gid)
        if (covIdx < 0) return -1
        buf[pos].gid =
          if (fmt == 1) {
            (gid + s16(sAbs + 4)) and 0xFFFF
          } else {
            u16(sAbs + 6 + 2 * covIdx)
          }
        pos + 1
      }
      2 -> {
        val covIdx = coverageIndex(sAbs + u16(sAbs + 2), gid)
        if (covIdx < 0) return -1
        val seqAbs = sAbs + u16(sAbs + 6 + 2 * covIdx)
        val count = u16(seqAbs)
        if (count == 0) return -1
        val template = buf[pos]
        buf[pos].gid = u16(seqAbs + 2)
        if (count > 1) {
          val extras = ArrayList<GlyphEntry>(count - 1)
          for (k in 1 until count) {
            extras.add(
              GlyphEntry(
                gid = u16(seqAbs + 2 + 2 * k),
                mask = template.mask,
                cluster = template.cluster,
              )
            )
          }
          buf.addAll(pos + 1, extras)
        }
        pos + count
      }
      4 -> {
        val covIdx = coverageIndex(sAbs + u16(sAbs + 2), gid)
        if (covIdx < 0) return -1
        val ligSetAbs = sAbs + u16(sAbs + 6 + 2 * covIdx)
        val ligCount = u16(ligSetAbs)
        for (k in 0 until ligCount) {
          val ligAbs = ligSetAbs + u16(ligSetAbs + 2 + 2 * k)
          val ligGid = u16(ligAbs)
          val compCount = u16(ligAbs + 2)
          val matched = IntArray(compCount)
          matched[0] = pos
          var cur = pos + 1
          var ok = true
          for (m in 0 until compCount - 1) {
            while (cur < buf.size && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur++
            if (cur >= buf.size || buf[cur].gid != u16(ligAbs + 4 + 2 * m)) {
              ok = false
              break
            }
            matched[m + 1] = cur
            cur++
          }
          if (ok) {
            buf[pos].gid = ligGid
            for (m in compCount - 1 downTo 1) {
              buf.removeAt(matched[m])
            }
            return pos + 1
          }
        }
        -1
      }
      6 -> applyChainingContextSubst(sAbs, buf, pos, lFlag, markSetIdx)
      else -> -1
    }
  }

  private fun applyChainingContextSubst(
    sAbs: Int,
    buf: ArrayList<GlyphEntry>,
    pos: Int,
    lFlag: Int,
    markSetIdx: Int,
  ): Int {
    val fmt = u16(sAbs)
    val gid = buf[pos].gid
    if (fmt == 3) {
      val bc = u16(sAbs + 2)
      var p0 = sAbs + 4
      val backCovsBase = p0
      p0 += 2 * bc
      val ic = u16(p0)
      p0 += 2
      val inCovsBase = p0
      p0 += 2 * ic
      val lc = u16(p0)
      p0 += 2
      val lookCovsBase = p0
      p0 += 2 * lc
      val sCount = u16(p0)
      val recsBase = p0 + 2

      if (ic == 0 || coverageIndex(sAbs + u16(inCovsBase), gid) < 0) return -1

      val inIndices = IntArray(ic)
      inIndices[0] = pos
      var cur = pos + 1
      for (m in 1 until ic) {
        while (cur < buf.size && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur++
        if (cur >= buf.size || coverageIndex(sAbs + u16(inCovsBase + 2 * m), buf[cur].gid) < 0) {
          return -1
        }
        inIndices[m] = cur
        cur++
      }

      cur = pos - 1
      for (m in 0 until bc) {
        while (cur >= 0 && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur--
        if (cur < 0 || coverageIndex(sAbs + u16(backCovsBase + 2 * m), buf[cur].gid) < 0) {
          return -1
        }
        cur--
      }

      cur = inIndices[ic - 1] + 1
      for (m in 0 until lc) {
        while (cur < buf.size && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur++
        if (cur >= buf.size || coverageIndex(sAbs + u16(lookCovsBase + 2 * m), buf[cur].gid) < 0) {
          return -1
        }
        cur++
      }

      var endPos = inIndices[ic - 1] + 1
      for (k in 0 until sCount) {
        val seqIdx = u16(recsBase + 4 * k)
        val nestedLookup = u16(recsBase + 4 * k + 2)
        if (seqIdx !in inIndices.indices) continue
        val targetPos = inIndices[seqIdx]
        val oldSize = buf.size
        applyLookupAt(nestedLookup, buf, targetPos)
        val deltaLen = buf.size - oldSize
        if (deltaLen != 0) {
          for (j in inIndices.indices) {
            if (inIndices[j] > targetPos) inIndices[j] += deltaLen
          }
          endPos += deltaLen
        }
      }
      return endPos
    } else if (fmt == 1 || fmt == 2) {
      if (coverageIndex(sAbs + u16(sAbs + 2), gid) < 0) return -1
      val bCls: Int
      val iCls: Int
      val lCls: Int
      val rSetRel: Int
      if (fmt == 1) {
        val covIdx = coverageIndex(sAbs + u16(sAbs + 2), gid)
        bCls = 0
        iCls = 0
        lCls = 0
        rSetRel = u16(sAbs + 6 + 2 * covIdx)
      } else {
        bCls = sAbs + u16(sAbs + 4)
        iCls = sAbs + u16(sAbs + 6)
        lCls = sAbs + u16(sAbs + 8)
        val cls = classOf(iCls, gid)
        val rSetCount = u16(sAbs + 10)
        if (cls >= rSetCount) return -1
        rSetRel = u16(sAbs + 12 + 2 * cls)
      }
      if (rSetRel == 0) return -1
      val rSetAbs = sAbs + rSetRel
      val rCount = u16(rSetAbs)
      for (k in 0 until rCount) {
        val ruleAbs = rSetAbs + u16(rSetAbs + 2 + 2 * k)
        val bc = u16(ruleAbs)
        var p0 = ruleAbs + 2
        val backBase = p0
        p0 += 2 * bc
        val ic = u16(p0)
        p0 += 2
        val inBase = p0
        p0 += 2 * (ic - 1)
        val lc = u16(p0)
        p0 += 2
        val lookBase = p0
        p0 += 2 * lc
        val sCount = u16(p0)
        val recsBase = p0 + 2

        val inIndices = IntArray(ic)
        inIndices[0] = pos
        var cur = pos + 1
        var ok = true
        for (m in 0 until ic - 1) {
          val expected = u16(inBase + 2 * m)
          while (cur < buf.size && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur++
          val matches =
            cur < buf.size &&
              if (fmt == 1) buf[cur].gid == expected else classOf(iCls, buf[cur].gid) == expected
          if (!matches) {
            ok = false
            break
          }
          inIndices[m + 1] = cur
          cur++
        }
        if (!ok) continue

        cur = pos - 1
        for (m in 0 until bc) {
          val expected = u16(backBase + 2 * m)
          while (cur >= 0 && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur--
          val matches =
            cur >= 0 &&
              if (fmt == 1) buf[cur].gid == expected else classOf(bCls, buf[cur].gid) == expected
          if (!matches) {
            ok = false
            break
          }
          cur--
        }
        if (!ok) continue

        cur = inIndices[ic - 1] + 1
        for (m in 0 until lc) {
          val expected = u16(lookBase + 2 * m)
          while (cur < buf.size && shouldSkip(buf[cur].gid, lFlag, markSetIdx)) cur++
          val matches =
            cur < buf.size &&
              if (fmt == 1) buf[cur].gid == expected else classOf(lCls, buf[cur].gid) == expected
          if (!matches) {
            ok = false
            break
          }
          cur++
        }
        if (!ok) continue

        var endPos = inIndices[ic - 1] + 1
        for (r in 0 until sCount) {
          val seqIdx = u16(recsBase + 4 * r)
          val nestedLookup = u16(recsBase + 4 * r + 2)
          if (seqIdx !in inIndices.indices) continue
          val targetPos = inIndices[seqIdx]
          val oldSize = buf.size
          applyLookupAt(nestedLookup, buf, targetPos)
          val deltaLen = buf.size - oldSize
          if (deltaLen != 0) {
            for (j in inIndices.indices) {
              if (inIndices[j] > targetPos) inIndices[j] += deltaLen
            }
            endPos += deltaLen
          }
        }
        return endPos
      }
    }
    return -1
  }

  private fun shouldSkip(gid: Int, lFlag: Int, markSetIdx: Int): Boolean {
    if (gdefClassDefOffset == 0) return false
    val gClass = classOf(gdefClassDefOffset, gid)
    if (gClass == 1 && (lFlag and 0x0002) != 0) return true
    if (gClass == 2 && (lFlag and 0x0004) != 0) return true
    if (gClass == 3) {
      if ((lFlag and 0x0008) != 0) return true
      val mat = (lFlag ushr 8) and 0xFF
      if (mat != 0 && gdefMarkAttachOffset != 0 && classOf(gdefMarkAttachOffset, gid) != mat) {
        return true
      }
      if ((lFlag and 0x0010) != 0 && markSetIdx in markSetOffsets.indices) {
        if (coverageIndex(markSetOffsets[markSetIdx], gid) < 0) return true
      }
    }
    return false
  }

  private fun coverageIndex(covOff: Int, gid: Int): Int {
    val fmt = u16(covOff)
    val count = u16(covOff + 2)
    if (fmt == 1) {
      var lo = 0
      var hi = count - 1
      while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val g = u16(covOff + 4 + 2 * mid)
        when {
          g == gid -> return mid
          g < gid -> lo = mid + 1
          else -> hi = mid - 1
        }
      }
      return -1
    } else if (fmt == 2) {
      var lo = 0
      var hi = count - 1
      while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val recOff = covOff + 4 + 6 * mid
        val start = u16(recOff)
        val end = u16(recOff + 2)
        when {
          gid < start -> hi = mid - 1
          gid > end -> lo = mid + 1
          else -> return u16(recOff + 4) + (gid - start)
        }
      }
      return -1
    }
    return -1
  }

  private fun classOf(classDefOff: Int, gid: Int): Int {
    val fmt = u16(classDefOff)
    if (fmt == 1) {
      val start = u16(classDefOff + 2)
      val count = u16(classDefOff + 4)
      return if (gid >= start && gid < start + count) {
        u16(classDefOff + 6 + 2 * (gid - start))
      } else {
        0
      }
    } else if (fmt == 2) {
      val count = u16(classDefOff + 2)
      var lo = 0
      var hi = count - 1
      while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val recOff = classDefOff + 4 + 6 * mid
        val start = u16(recOff)
        val end = u16(recOff + 2)
        when {
          gid < start -> hi = mid - 1
          gid > end -> lo = mid + 1
          else -> return u16(recOff + 4)
        }
      }
      return 0
    }
    return 0
  }

  private fun parsePostNames(postOff: Int, postLen: Int, count: Int): Array<String> {
    val ver = u32(postOff)
    if (ver != 0x00020000L) return Array(count) { "" }
    val n = minOf(count, u16(postOff + 32))
    val idxArr = IntArray(n) { i -> u16(postOff + 34 + 2 * i) }
    var p = postOff + 34 + 2 * n
    val end = postOff + postLen
    val extra = ArrayList<String>(count)
    while (p < end) {
      val len = data[p].toInt() and 0xFF
      if (p + 1 + len > end) break
      extra.add(String(data, p + 1, len, Charsets.ISO_8859_1))
      p += 1 + len
    }
    return Array(count) { i ->
      if (i >= n) ""
      else {
        val idx = idxArr[i]
        if (idx < 258) "" else extra.getOrElse(idx - 258) { "" }
      }
    }
  }

  private fun parseCmapFormat4(cmapOff: Int): Pair<Map<Int, Int>, Map<Int, Char>> {
    val numSub = u16(cmapOff + 2)
    val forward = HashMap<Int, Int>(768)
    val reverse = HashMap<Int, Char>(768)
    for (i in 0 until numSub) {
      val pid = u16(cmapOff + 4 + 8 * i)
      val eid = u16(cmapOff + 6 + 8 * i)
      val subOff = u32(cmapOff + 8 + 8 * i).toInt()
      if ((pid == 3 && eid == 1) || (pid == 0 && eid == 3)) {
        val sub = cmapOff + subOff
        if (u16(sub) != 4) continue
        val segCount = u16(sub + 6) / 2
        val endBase = sub + 14
        val startBase = sub + 16 + 2 * segCount
        val deltaBase = sub + 16 + 4 * segCount
        val rangeBase = sub + 16 + 6 * segCount
        for (j in 0 until segCount) {
          val ec = u16(endBase + 2 * j)
          val sc = u16(startBase + 2 * j)
          if (sc == 0xFFFF) break
          val delta = s16(deltaBase + 2 * j)
          val ro = u16(rangeBase + 2 * j)
          for (cp in sc..ec) {
            val gid =
              if (ro == 0) {
                (cp + delta) and 0xFFFF
              } else {
                val glyphOff = rangeBase + 2 * j + ro + 2 * (cp - sc)
                val raw = u16(glyphOff)
                if (raw != 0) (raw + delta) and 0xFFFF else 0
              }
            if (gid != 0) {
              forward[cp] = gid
              if (!reverse.containsKey(gid)) {
                reverse[gid] = cp.toChar()
              }
            }
          }
        }
        if (forward.isNotEmpty()) break
      }
    }
    return forward to reverse
  }

  private fun findArabDefaultFeatures(scriptBase: Int): IntArray {
    val scriptCount = u16(scriptBase)
    for (i in 0 until scriptCount) {
      val tag = asciiTag(scriptBase + 2 + 6 * i)
      if (tag == "arab") {
        val sAbs = scriptBase + u16(scriptBase + 6 + 6 * i)
        val defLangRel = u16(sAbs)
        if (defLangRel != 0) {
          val dl = sAbs + defLangRel
          val fCount = u16(dl + 4)
          return IntArray(fCount) { j -> u16(dl + 6 + 2 * j) }
        }
      }
    }
    return IntArray(0)
  }

  private fun decodeGlyphToUnicode(glyphName: String, cmapFallback: Char?): String {
    if (glyphName.isNotEmpty()) {
      val base = glyphName.substringBefore('.')
      if (base.startsWith("uni") && base.length >= 7 && (base.length - 3) % 4 == 0) {
        val chunkCount = (base.length - 3) / 4
        val sb = StringBuilder(chunkCount)
        var valid = true
        for (k in 0 until chunkCount) {
          val hex = base.substring(3 + 4 * k, 7 + 4 * k)
          val code = hex.toIntOrNull(16)
          if (code == null) {
            valid = false
            break
          }
          sb.append(code.toChar())
        }
        if (valid) return sb.toString()
      }
    }
    return cmapFallback?.toString() ?: ""
  }

  private fun parseTableDirectory(bytes: ByteArray): Map<String, Int> {
    val numTables = ((bytes[4].toInt() and 0xFF) shl 8) or (bytes[5].toInt() and 0xFF)
    val map = HashMap<String, Int>(numTables)
    for (i in 0 until numTables) {
      val entry = 12 + i * 16
      val tag = String(bytes, entry, 4, Charsets.ISO_8859_1)
      val off =
        ((bytes[entry + 8].toInt() and 0xFF) shl 24) or
          ((bytes[entry + 9].toInt() and 0xFF) shl 16) or
          ((bytes[entry + 10].toInt() and 0xFF) shl 8) or
          (bytes[entry + 11].toInt() and 0xFF)
      map[tag] = off
    }
    return map
  }

  private fun tablesLength(bytes: ByteArray, targetTag: String): Int {
    val numTables = ((bytes[4].toInt() and 0xFF) shl 8) or (bytes[5].toInt() and 0xFF)
    for (i in 0 until numTables) {
      val entry = 12 + i * 16
      val tag = String(bytes, entry, 4, Charsets.ISO_8859_1)
      if (tag == targetTag) {
        return ((bytes[entry + 12].toInt() and 0xFF) shl 24) or
          ((bytes[entry + 13].toInt() and 0xFF) shl 16) or
          ((bytes[entry + 14].toInt() and 0xFF) shl 8) or
          (bytes[entry + 15].toInt() and 0xFF)
      }
    }
    return 0
  }

  private fun u16(offset: Int): Int =
    ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

  private fun s16(offset: Int): Int =
    (data[offset].toInt() shl 8) or (data[offset + 1].toInt() and 0xFF)

  private fun u32(offset: Int): Long =
    ((data[offset].toLong() and 0xFF) shl 24) or
      ((data[offset + 1].toLong() and 0xFF) shl 16) or
      ((data[offset + 2].toLong() and 0xFF) shl 8) or
      (data[offset + 3].toLong() and 0xFF)

  private fun asciiTag(offset: Int): String =
    String(data, offset, 4, Charsets.ISO_8859_1)

  companion object {
    private const val MASK_FINA = 1
    private const val MASK_MEDI = 2
    private const val MASK_INIT = 4

    private const val JOIN_U = 0
    private const val JOIN_R = 1
    private const val JOIN_D = 2
    private const val JOIN_C = 3
    private const val JOIN_T = 4

    @Volatile private var cachedInstance: TashkeelEngine? = null

    fun getInstance(context: Context): TashkeelEngine {
      cachedInstance?.let { return it }
      return synchronized(this) {
        cachedInstance
          ?: context.assets.open("TashkeelKitab.ttf").use(::fromStream).also {
            cachedInstance = it
          }
      }
    }

    fun fromStream(input: InputStream): TashkeelEngine =
      TashkeelEngine(input.readBytes())

    private fun arabicJoiningType(ch: Char): Int {
      return when (ch) {
        '\u0622', '\u0623', '\u0624', '\u0625', '\u0627', '\u0629',
        '\u062F', '\u0630', '\u0631', '\u0632', '\u0648',
        '\u0671', '\u0672', '\u0673', '\u0675', '\u06C0',
        '\u06C3', '\u06C4', '\u06C5', '\u06C6', '\u06C7', '\u06C8',
        '\u06C9', '\u06CA', '\u06CB', '\u06CD', '\u06CF', '\u06D2',
        '\u06D3', '\u06D5', '\u06EE', '\u06EF' -> JOIN_R

        '\u0626', '\u0628', '\u062A', '\u062B', '\u062C', '\u062D',
        '\u062E', '\u0633', '\u0634', '\u0635', '\u0636', '\u0637',
        '\u0638', '\u0639', '\u063A', '\u0641', '\u0642', '\u0643',
        '\u0644', '\u0645', '\u0646', '\u0647', '\u0649', '\u064A',
        '\u066E', '\u066F', '\u0678', '\u0679', '\u067A', '\u067B',
        '\u067E', '\u067F', '\u0680', '\u0686', '\u0688', '\u0698',
        '\u06A9', '\u06AF', '\u06BE', '\u06CC', '\u06CE', '\u06D0' -> JOIN_D

        '\u0640' -> JOIN_C

        else -> {
          val code = ch.code
          if (
            TashkeelTextUtils.isArabicDiacritic(ch) ||
            code in 0x0300..0x036F ||
            Character.getType(ch) == Character.NON_SPACING_MARK.toInt()
          ) {
            JOIN_T
          } else {
            JOIN_U
          }
        }
      }
    }
  }
}
