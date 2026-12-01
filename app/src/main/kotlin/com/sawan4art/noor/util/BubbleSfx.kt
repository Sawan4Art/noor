package com.sawan4art.noor.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * صوت فقاعة الماء — v1.92 (بلاغ المالك: «تصدر صوت فقاعه ماء عند الضغط
 * عليها») — ضغطةُ بطاقات المواقيت تُصدر «بلوب» ماءً قصيراً من مورد
 * التطبيق المدمج، بSoundPool خفيفٍ للنقرات القصيرة على ستريم
 * تنبيهات النظام فيُسمع حتى مع الخلفيات الأخرى.
 */
object BubbleSfx {

    private var pool: SoundPool? = null
    private var soundId = 0

    fun play(context: Context) {
        val p = pool ?: runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build()
        }.getOrNull() ?: return
        val firstLoad = pool == null
        pool = p
        if (firstLoad) {
            soundId = p.load(context, com.sawan4art.noor.R.raw.bubble_pop, 1)
        }
        p.play(soundId, 0.8f, 0.8f, 1, 0, 1f)
    }
}
