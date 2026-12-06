package com.fretpro.project

/** One passage of the training roadmap, with the section that holds it. */
data class TrainingRoadmapStep(
    val section: SongSection,
    val passageIndex: Int,
    val passage: ScalePassage,
)

/**
 * All passages of a song project, in song order.
 *
 * The player steps through it. After the last passage, it wraps to the first.
 * No project gives an empty roadmap.
 */
class TrainingRoadmap(project: SongProject?) {
    val steps: List<TrainingRoadmapStep> = project?.sections.orEmpty().flatMap { section ->
        section.scaleRoadmap.mapIndexed { index, passage ->
            TrainingRoadmapStep(section, index, passage)
        }
    }

    /** The index of the step for this section and passage, or null when no step matches. */
    fun indexOf(sectionId: String?, passageIndex: Int?): Int? {
        if (sectionId == null || passageIndex == null) return null
        return steps.indexOfFirst { it.section.id == sectionId && it.passageIndex == passageIndex }
            .takeIf { it >= 0 }
    }

    /** The index after [index]. After the last step, it is the first. [index] must be a step index. */
    fun nextIndex(index: Int): Int {
        require(index in steps.indices) { "No step at index $index." }
        return (index + 1).mod(steps.size)
    }

    /** The index before [index]. Before the first step, it is the last. [index] must be a step index. */
    fun previousIndex(index: Int): Int {
        require(index in steps.indices) { "No step at index $index." }
        return (index - 1).mod(steps.size)
    }

    /** The step after [index], or null when the roadmap has fewer than two steps or [index] is not a step index. */
    fun upcomingAfter(index: Int): TrainingRoadmapStep? =
        steps.takeIf { it.size > 1 && index in it.indices }?.get(nextIndex(index))
}
