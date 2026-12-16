package ee.ut.udukaart

data class KeepSite(
    val className: String,
    val caller: String
)

data class KeepEvidence(
    val site: KeepSite,
    val evidence: String?
)

enum class KeepProblem {
    MISSING_SITE,
    BROAD_RULE
}

data class KeepFinding(
    val problem: KeepProblem,
    val detail: String
)

val udukaartKeepSites = listOf(

    KeepSite(
        "ee.ut.udukaart.UdukaartApplication",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.MainActivity",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.CityPickerActivity",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.TrackingService",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.DiscoveryTile",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.ActivityTransitionReceiver",
        "Android Manifest"
    ),

    KeepSite(
        "ee.ut.udukaart.UdukaartDatabase_Impl",
        "Room"
    ),

    KeepSite(
        "ee.ut.udukaart.VisitCheckWorker",
        "WorkManager"
    ),

    KeepSite(
        "ee.ut.udukaart.RetentionWorker",
        "WorkManager"
    ),

    KeepSite(
        "ee.ut.udukaart.C14ChainWorker",
        "WorkManager"
    )
)

fun collectKeepEvidence(
    seeds: String,
    sites: List<KeepSite> =
        udukaartKeepSites
): List<KeepEvidence> {

    val lines =
        seeds.lineSequence()
            .map { it.trim() }
            .toList()

    return sites.map { site ->

        val evidence =
            lines.firstOrNull {

                it == site.className ||

                        it.startsWith(
                            "${site.className}:"
                        )
            }

        KeepEvidence(
            site,
            evidence
        )
    }
}

fun checkKeepRules(
    evidence: List<KeepEvidence>,
    ownRules: String,
    sites: List<KeepSite> =
        udukaartKeepSites
): List<KeepFinding> {

    val findings =
        mutableListOf<KeepFinding>()

    for (site in sites) {

        val item =
            evidence.firstOrNull {
                it.site.className ==
                        site.className
            }

        if (item?.evidence.isNullOrBlank()) {

            findings.add(

                KeepFinding(

                    KeepProblem.MISSING_SITE,

                    site.className
                )
            )
        }
    }

    val broadRule = Regex(
        """^-keep(?:,[^\s]+)*\s+(?:class|interface)\s+(?:\*\*?|\w+(?:\.\w+)*\.\*\*?)(?:\s|\{|$)"""
    )

    ownRules.lineSequence()
        .map {
            it.substringBefore("#").trim()
        }
        .filter {
            broadRule.containsMatchIn(it)
        }
        .forEach { rule ->

            findings.add(

                KeepFinding(
                    KeepProblem.BROAD_RULE,
                    rule
                )
            )
        }

    return findings
}

fun keepRuleSources(
    configuration: String
): Set<String> {

    val sources =
        linkedSetOf<String>()

    val section =
        "The proguard configuration file " +
                "for the following section is"

    configuration.lineSequence()
        .forEach { rawLine ->

            val line = rawLine.trim()

            if (
                line.startsWith("#") &&
                line.contains(section)
            ) {

                val source =
                    line.substringAfter(section)
                        .trim()
                        .removePrefix(":")
                        .trim()
                        .trim('\'', '"')

                if (source.isNotBlank()) {

                    sources.add(source)
                }
            }
        }

    return sources
}

fun hasRetrofitRules(
    configuration: String
): Boolean {

    return configuration.contains(
        "retrofit2.http."
    ) &&

            configuration.contains(
                "Signature"
            )
}