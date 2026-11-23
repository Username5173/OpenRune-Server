package org.rsmod.content.minigames.gotr

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.types.MoveRestrict
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.ResourceLock

@ResourceLock("ServerCacheManager")
class GotrNpcConfigTest {
    @Test
    fun `temple npcs keep their recorded facing and wander`() {
        val greatGuardian = npc("npc.gotr_great_guardian")
        assertEquals(0, greatGuardian.wanderRange)
        assertEquals(MoveRestrict.NoMove, greatGuardian.moveRestrict)

        val tamara = npc("npc.gotr_tamara_parent")
        assertEquals(1, tamara.wanderRange)
        assertEquals(MoveRestrict.Normal, tamara.moveRestrict)

        val cordelia = npc("npc.gotr_cordelia")
        assertEquals(1, cordelia.wanderRange)
        assertEquals(MoveRestrict.Normal, cordelia.moveRestrict)

        val felix = npc("npc.gotr_reward_trader")
        assertEquals(0, felix.wanderRange)
        assertEquals(MoveRestrict.NoMove, felix.moveRestrict)

        val catalyticGuardian = npc("npc.dt2_catalytic_guardian")
        assertEquals(0, catalyticGuardian.wanderRange)
        assertEquals(MoveRestrict.NoMove, catalyticGuardian.moveRestrict)
    }

    private fun npc(name: String) = checkNotNull(ServerCacheManager.getNpc(name.asRSCM())) { name }

    companion object {
        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
        }
    }
}
