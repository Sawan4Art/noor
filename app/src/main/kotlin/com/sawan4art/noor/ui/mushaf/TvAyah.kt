package com.sawan4art.noor.ui.mushaf

/**
 * آيةٌ معروضةٌ على شاشة التلفاز — السورة والرقم والاسم والنص المنقّى
 * بـ[com.sawan4art.noor.domain.mushaf.MushafSearch.displayAyah] فتعرضه
 * التصميمات الستة كاملاً بالتشكيل وبلونٍ واحدٍ بلا تمييز.
 */
data class TvAyah(
    val sura: Int,
    val ayah: Int,
    val suraName: String,
    val text: String,
)
