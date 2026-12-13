package com.example.domain.model

data class CameraSpec(
    val code: String,
    val displayName: String,
    val shortName: String,
    val description: String,
    val apiQueryToken: String
)

data class MissionProfile(
    val missionId: MissionId,
    val name: String,
    val roverName: String,
    val landingSite: String,
    val operationalYears: String,
    val isActive: Boolean,
    val summary: String,
    val archiveStatus: ArchiveStatus,
    val archiveNote: String,
    val officialArchiveUrl: String,
    val supportsSolFilter: Boolean,
    val supportsEarthDateFilter: Boolean,
    val supportsCameraFilter: Boolean,
    val cameras: List<CameraSpec>
)
