package com.tsagent.app

/**
 * The plan persona (plan 1). Every plan has its own look (a real 3D scene, see Plan3DView) and its own AI system
 * (specialist instructions, model tier, token budget, optional web search). See PlanAi for how it is applied.
 */
object PlanCatalog {
    class Plan(
        val n: Int,
        val name: String,
        val accent: Int,
        val motion: String,
        val desc: String,
        val features: String,
        /** Specialist instructions that are added to every AI request while this plan is active. */
        val role: String,
        /** 1 = fast / light, 2 = balanced, 3 = deep thinking. Used as the TS Cloud tier and as the token budget class. */
        val tier: Int,
        /** Multiplier for the answer length budget. */
        val tokenMul: Float,
        /** Web search is switched on for long answers while this plan is active. */
        val search: Boolean
    )

    val all: List<Plan> = listOf(
        Plan(1, "Neural Core", 0xFF2EEBE0.toInt(), "NEURAL PROCESSING PULSE",
            "Advanced AI workspace: the deepest general reasoning mode.",
            "CORE PROCESSING  •  DEEP REASONING  •  AI WORKSPACE",
            "You are the Neural Core engine: the most careful, deep-thinking general assistant. Think through the problem step by step before answering, check your own result, and give a complete, correct answer.",
            3, 1.4f, false),
    )

    fun get(n: Int): Plan = all[(n - 1).coerceIn(0, all.size - 1)]
}
