package com.xyoye.subtitle

import com.xyoye.common_component.weight.ToastCenter
import com.xyoye.subtitle.exception.FatalParsingException
import com.xyoye.subtitle.format.FormatFactory
import com.xyoye.subtitle.info.TimedTextObject
import java.io.File

/**
 * Created by xyoye on 2020/12/14.
 *
 * 外挂字幕控制器
 */

class ExternalSubtitleManager {
    private var mTimedTextObject: TimedTextObject? = null

    fun loadSubtitle(subtitlePath: String): Boolean {
        mTimedTextObject = parserSource(subtitlePath)
        return mTimedTextObject != null
    }

    fun getSubtitle(position: Long): MixedSubtitle? {
        if (mTimedTextObject == null) {
            return null
        }
        return MixedSubtitle(SubtitleType.TEXT, findSubtitle(position))
    }

    fun release() {
        mTimedTextObject = null
    }

    /**
     * 在所有字幕中找当前时间的字幕
     */
    private fun findSubtitle(position: Long): MutableList<SubtitleText> {
        val subtitleList = mutableListOf<SubtitleText>()
        val captions = mTimedTextObject?.captions
            ?: return subtitleList

        //字幕按开始时间排序，遍历至当前进度，取当前时间字幕
        for (caption in captions.values) {
            val captionStartMs = caption.start.getMseconds()
            val captionEndMs = caption.end.getMseconds()

            //1ms容错
            if (position < captionStartMs - 1) {
                break
            }

            //1ms容错
            if (position >= captionStartMs - 1L && position <= captionEndMs) {
                subtitleList.addAll(SubtitleUtils.caption2Subtitle(caption))
            }
        }


        return subtitleList
    }


    private fun parserSource(subtitlePath: String): TimedTextObject? {
        try {
            if (subtitlePath.isNotEmpty()) {
                //解析字幕文件
                val subtitleFile = File(subtitlePath)
                if (subtitleFile.exists()) {
                    val format = FormatFactory.findFormat(subtitlePath)
                    if (format == null) {
                        ToastCenter.showOriginalToast("不支持的外挂字幕格式")
                        return null
                    }
                    val subtitleObj = format.parseFile(subtitleFile)
                    if (subtitleObj.captions.size == 0) {
                        ToastCenter.showOriginalToast("外挂字幕内容为空")
                        return null
                    }
                    return subtitleObj
                }
            }
        } catch (e: FatalParsingException) {
            e.printStackTrace()
            ToastCenter.showOriginalToast("解析外挂字幕文件失败")
        }
        return null
    }
}