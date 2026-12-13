package com.example.domain

import com.example.domain.model.ArchiveStatus
import com.example.domain.model.CameraSpec
import com.example.domain.model.MissionId
import com.example.domain.model.MissionProfile

object MissionCatalog {

    val missions: List<MissionProfile> = listOf(
        MissionProfile(
            missionId = MissionId.PERSEVERANCE,
            name = "Mars 2020 — Perseverance",
            roverName = "Perseverance",
            landingSite = "Jezero Crater (18.38°N, 77.58°E)",
            operationalYears = "2021 – Present (Active)",
            isActive = true,
            summary = "Car-sized astrobiology rover investigating ancient lakebed deposits in Jezero Crater with advanced Mastcam-Z, SuperCam, and WATSON optics.",
            archiveStatus = ArchiveStatus.LIVE_RAW_FEED,
            archiveNote = "Direct raw downlink browse feed via NASA/JPL Mars 2020 JSON endpoint. Supports Sol range, camera, and full-resolution PNG/JPG access.",
            officialArchiveUrl = "https://mars.nasa.gov/mars2020/multimedia/raw-images/",
            supportsSolFilter = true,
            supportsEarthDateFilter = false,
            supportsCameraFilter = true,
            cameras = listOf(
                CameraSpec("NAVCAM_LEFT", "Left Navigation Camera", "Navcam L", "Wide-field mast engineering stereo camera for drive planning.", "NAVCAM_LEFT"),
                CameraSpec("NAVCAM_RIGHT", "Right Navigation Camera", "Navcam R", "Right mast engineering stereo navigation camera.", "NAVCAM_RIGHT"),
                CameraSpec("MCZ_LEFT", "Mastcam-Z Left", "Mastcam-Z L", "Zoomable multispectral panoramic science camera (left eye).", "MCZ_LEFT"),
                CameraSpec("MCZ_RIGHT", "Mastcam-Z Right", "Mastcam-Z R", "Zoomable multispectral panoramic science camera (right eye).", "MCZ_RIGHT"),
                CameraSpec("FRONT_HAZCAM_LEFT_A", "Front Left Hazcam A", "F-Hazcam L", "Forward chassis hazard-avoidance stereo camera.", "FRONT_HAZCAM_LEFT_A"),
                CameraSpec("FRONT_HAZCAM_RIGHT_A", "Front Right Hazcam A", "F-Hazcam R", "Forward chassis hazard-avoidance stereo camera.", "FRONT_HAZCAM_RIGHT_A"),
                CameraSpec("REAR_HAZCAM_LEFT", "Rear Left Hazcam", "R-Hazcam L", "Aft chassis hazard-avoidance stereo camera.", "REAR_HAZCAM_LEFT"),
                CameraSpec("REAR_HAZCAM_RIGHT", "Rear Right Hazcam", "R-Hazcam R", "Aft chassis hazard-avoidance stereo camera.", "REAR_HAZCAM_RIGHT"),
                CameraSpec("SUPERCAM_RMI", "SuperCam Remote Micro-Imager", "SuperCam RMI", "High-magnification telescopic imager paired with laser spectrometer.", "SUPERCAM_RMI"),
                CameraSpec("SHERLOC_WATSON", "SHERLOC WATSON", "WATSON", "Robotic arm color macro camera for fine rock grain inspection.", "SHERLOC_WATSON"),
                CameraSpec("SKYCAM", "MEDA Skycam", "Skycam", "Upward-looking atmospheric dust and cloud opacity camera.", "SKYCAM"),
                CameraSpec("CACHECAM", "Sample Caching Camera", "Cachecam", "Internal body camera inspecting drilled core tubes before sealing.", "CACHECAM")
            )
        ),
        MissionProfile(
            missionId = MissionId.CURIOSITY,
            name = "Mars Science Laboratory — Curiosity",
            roverName = "Curiosity",
            landingSite = "Gale Crater (5.4°S, 137.8°E)",
            operationalYears = "2012 – Present (Active)",
            isActive = true,
            summary = "Nuclear-powered laboratory ascending Mount Sharp in Gale Crater to study habitable ancient Martian environments.",
            archiveStatus = ArchiveStatus.LIVE_RAW_FEED,
            archiveNote = "Direct raw downlink feed via NASA/JPL MSL Raw Image Items endpoint. Supports Sol range and instrument filtering.",
            officialArchiveUrl = "https://mars.nasa.gov/msl/multimedia/raw-images/",
            supportsSolFilter = true,
            supportsEarthDateFilter = false,
            supportsCameraFilter = true,
            cameras = listOf(
                CameraSpec("MAST_LEFT", "Mast Camera Left", "Mastcam L", "34mm fixed-focal-length science color camera on the mast.", "MAST_LEFT"),
                CameraSpec("MAST_RIGHT", "Mast Camera Right", "Mastcam R", "100mm telephoto science color camera on the mast.", "MAST_RIGHT"),
                CameraSpec("NAVCAM", "Navigation Camera", "Navcam", "Monochrome mast stereo cameras used for terrain mapping.", "NAV_LEFT_A|NAV_RIGHT_A|NAV_LEFT_B|NAV_RIGHT_B"),
                CameraSpec("FHAZ", "Front Hazard Avoidance Camera", "FHAZ", "Forward-facing low-mounted engineering obstacle cameras.", "FHAZ_LEFT_A|FHAZ_RIGHT_A|FHAZ_LEFT_B|FHAZ_RIGHT_B"),
                CameraSpec("RHAZ", "Rear Hazard Avoidance Camera", "RHAZ", "Rear-facing engineering obstacle cameras.", "RHAZ_LEFT_A|RHAZ_RIGHT_A|RHAZ_LEFT_B|RHAZ_RIGHT_B"),
                CameraSpec("MAHLI", "Mars Hand Lens Imager", "MAHLI", "Robotic arm close-up color microscope imager.", "MAHLI"),
                CameraSpec("CHEMCAM_RMI", "ChemCam Remote Micro-Imager", "ChemCam RMI", "Telescopic black-and-white context imager for LIBS targets.", "CHEMCAM_RMI"),
                CameraSpec("MARDI", "Mars Descent Imager", "MARDI", "Downward-looking color imager beneath the rover chassis.", "MARDI")
            )
        ),
        MissionProfile(
            missionId = MissionId.OPPORTUNITY,
            name = "MER-B — Opportunity",
            roverName = "Opportunity",
            landingSite = "Meridiani Planum (1.95°S, 354.47°E)",
            operationalYears = "2004 – 2018 (Completed)",
            isActive = false,
            summary = "Record-setting Mars Exploration Rover that operated for nearly 15 Earth years across Meridiani Planum and Endeavour Crater.",
            archiveStatus = ArchiveStatus.PDS_ONLY_LIMITED,
            archiveNote = "Live per-sol raw JSON API is discontinued for MER-B (full scientific datasets reside in NASA PDS). Showing verified NASA Image & Video Library mission photographs.",
            officialArchiveUrl = "https://pds-imaging.jpl.nasa.gov/portal/mer_mission.html",
            supportsSolFilter = false,
            supportsEarthDateFilter = false,
            supportsCameraFilter = false,
            cameras = listOf(
                CameraSpec("PANCAM", "Panoramic Camera (PDS Archive)", "Pancam", "Historical stereo multispectral camera — per-sol raw feed archived in PDS only.", ""),
                CameraSpec("NAVCAM", "Navigation Camera (PDS Archive)", "Navcam", "Historical mast navigation camera — archived in PDS.", ""),
                CameraSpec("HAZCAM", "Hazard Avoidance Cameras (PDS Archive)", "Hazcam", "Historical chassis obstacle cameras — archived in PDS.", ""),
                CameraSpec("MI", "Microscopic Imager (PDS Archive)", "MI", "Robotic arm hand-lens imager — archived in PDS.", "")
            )
        ),
        MissionProfile(
            missionId = MissionId.SPIRIT,
            name = "MER-A — Spirit",
            roverName = "Spirit",
            landingSite = "Gusev Crater (14.57°S, 175.47°E)",
            operationalYears = "2004 – 2010 (Completed)",
            isActive = false,
            summary = "Twin Mars Exploration Rover that climbed Husband Hill and uncovered hydrothermal silica deposits in Gusev Crater.",
            archiveStatus = ArchiveStatus.PDS_ONLY_LIMITED,
            archiveNote = "Live per-sol raw JSON API is discontinued for MER-A (full scientific datasets reside in NASA PDS). Showing verified NASA Image & Video Library mission photographs.",
            officialArchiveUrl = "https://pds-imaging.jpl.nasa.gov/portal/mer_mission.html",
            supportsSolFilter = false,
            supportsEarthDateFilter = false,
            supportsCameraFilter = false,
            cameras = listOf(
                CameraSpec("PANCAM", "Panoramic Camera (PDS Archive)", "Pancam", "Historical stereo multispectral camera — archived in PDS.", ""),
                CameraSpec("NAVCAM", "Navigation Camera (PDS Archive)", "Navcam", "Historical mast navigation camera — archived in PDS.", ""),
                CameraSpec("HAZCAM", "Hazard Avoidance Cameras (PDS Archive)", "Hazcam", "Historical chassis obstacle cameras — archived in PDS.", ""),
                CameraSpec("MI", "Microscopic Imager (PDS Archive)", "MI", "Robotic arm hand-lens imager — archived in PDS.", "")
            )
        ),
        MissionProfile(
            missionId = MissionId.SOJOURNER,
            name = "Mars Pathfinder — Sojourner",
            roverName = "Sojourner",
            landingSite = "Ares Vallis (19.13°N, 33.22°W)",
            operationalYears = "1997 (Completed)",
            isActive = false,
            summary = "First wheeled rover to operate on Mars, demonstrating autonomous surface mobility and alpha-proton X-ray rock analysis.",
            archiveStatus = ArchiveStatus.PDS_ONLY_LIMITED,
            archiveNote = "No live raw JSON feed exists for 1997 Mars Pathfinder (scientific EDRs reside in NASA PDS). Showing verified NASA Image & Video Library historical photographs.",
            officialArchiveUrl = "https://pds-imaging.jpl.nasa.gov/portal/mpf_mission.html",
            supportsSolFilter = false,
            supportsEarthDateFilter = false,
            supportsCameraFilter = false,
            cameras = listOf(
                CameraSpec("ROVER_CAM", "Forward & Rear Rover Cameras (PDS)", "Rover Cam", "Monochrome & color imaging sensors on Sojourner chassis — archived in PDS.", ""),
                CameraSpec("IMP", "Imager for Mars Pathfinder (PDS)", "IMP", "Lander stereo mast camera that photographed Sojourner — archived in PDS.", "")
            )
        )
    )

    fun byId(missionId: MissionId): MissionProfile =
        missions.firstOrNull { it.missionId == missionId } ?: missions.first()
}
