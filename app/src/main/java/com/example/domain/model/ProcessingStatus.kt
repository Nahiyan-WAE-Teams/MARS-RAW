package com.example.domain.model

enum class ProcessingStatus(
    val shortLabel: String,
    val detailDescription: String
) {
    RAW_DOWNLINK_BROWSE(
        shortLabel = "RAW DOWNLINK",
        detailDescription = "Browser-friendly image generated directly from rover telemetry downlink without scientific editorial retouching."
    ),
    CURATED_PROCESSED(
        shortLabel = "CURATED / PROCESSED",
        detailDescription = "Published via NASA Image & Video Library; may be color-calibrated, contrast-stretched, cropped, or mosaicked."
    ),
    UNVERIFIED_PROCESSING(
        shortLabel = "PROCESSING UNVERIFIED",
        detailDescription = "Source metadata does not verify whether frame is raw or calibrated."
    )
}

enum class ArchiveStatus(val label: String) {
    LIVE_RAW_FEED("Live Raw JSON Feed"),
    NASA_LIBRARY_ARCHIVE("NASA Curated Image Archive"),
    PDS_ONLY_LIMITED("PDS Archive (Curated Press Images Available)")
}

enum class MissionId(val id: String) {
    PERSEVERANCE("mars2020"),
    CURIOSITY("msl"),
    OPPORTUNITY("opportunity"),
    SPIRIT("spirit"),
    SOJOURNER("sojourner");

    companion object {
        fun fromId(id: String): MissionId = entries.firstOrNull { it.id == id } ?: PERSEVERANCE
    }
}
