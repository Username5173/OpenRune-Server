package org.rsmod.content.bosses.dagannothkings

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import jakarta.inject.Inject
import org.rsmod.api.player.events.interact.HeldObjEvents
import org.rsmod.api.player.interact.HeldInteractions
import org.rsmod.api.player.output.mes
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.api.repo.npc.NpcRepository
import org.rsmod.api.repo.world.WorldRepository
import org.rsmod.api.script.onOpHeld5
import org.rsmod.api.script.onOpNpc1
import org.rsmod.game.entity.Npc
import org.rsmod.game.map.Direction
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.PluginScript
import org.rsmod.plugin.scripts.ScriptContext

class WaterbirthPetRock
@Inject
constructor(
    private val interactions: HeldInteractions,
    private val npcs: NpcRepository,
    private val world: WorldRepository,
) : PluginScript() {

    override fun ScriptContext.startup() {
        onOpHeld5(PET_ROCK) { dropPetRock(it) }
        onOpNpc1(PET_ROCK_NPC) { pickUp(it.npc) }
    }

    private suspend fun ProtectedAccess.dropPetRock(event: HeldObjEvents.Op5) {
        if (player.coords !in PAD_TILES) {
            interactions.drop(this, event.inventory, event.slot)
            return
        }
        if (npcs.findAll(player.coords).any()) {
            return
        }
        if (!invDel(inv, PET_ROCK, count = 1, slot = event.slot).success) {
            return
        }
        anim("seq.human_pickupfloor")
        val type = checkNotNull(ServerCacheManager.getNpc(PET_ROCK_NPC_TYPE.asRSCM(RSCMType.NPC)))
        val npc = Npc(type, player.coords).apply { respawnDir = Direction.South }
        npcs.add(npc, Int.MAX_VALUE)
        world.soundArea(player.coords, "synth.put_down", radius = 3)
    }

    private fun ProtectedAccess.pickUp(npc: Npc) {
        if (inv.isFull()) {
            mes("You don't have enough inventory space to pick that up.")
            return
        }
        npcs.del(npc, Int.MAX_VALUE)
        invAdd(inv, PET_ROCK, 1)
        soundSynth("synth.pick2")
    }

    private companion object {
        const val PET_ROCK = "obj.vt_useless_rock"
        const val PET_ROCK_NPC = "npc.dagannoth_dungeon_pressure_pet_rock"
        const val PET_ROCK_NPC_TYPE = PET_ROCK_NPC

        val PAD_TILES =
            setOf(
                CoordGrid(2490, 10130, 0),
                CoordGrid(2490, 10132, 0),
                CoordGrid(2490, 10146, 0),
                CoordGrid(2490, 10148, 0),
                CoordGrid(2490, 10162, 0),
                CoordGrid(2490, 10164, 0),
            )
    }
}
