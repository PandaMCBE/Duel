package fr.pandamcbe.duel.arenas;

import fr.pandamcbe.commons.DuelAccount;
import fr.pandamcbe.duel.Duel;
import fr.pandamcbe.duel.duelmanager.GiveKitsUtils;
import fr.pandamcbe.duel.duelmanager.runnables.DuelsRunnable;
import fr.pandamcbe.mGConstructorAPI.MGConstructorAPI;
import fr.pandamcbe.mGConstructorAPI.Team;
import fr.pandamcbe.mGConstructorAPI.arenas.Arena;
import fr.pandamcbe.mGConstructorAPI.managers.ArenaManager;
import fr.pandamcbe.mGConstructorAPI.managers.GameSessionManager;
import fr.pandamcbe.mgapi.Main;
import fr.pandamcbe.mgapi.serverutilapi.enums_strings.AllNames;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class DuelArenaManager extends ArenaManager {
    //La classe est appelée dans l'onEnable donc tout ce qui est hors des méthodes est exécuté au démarrage du plugin

    private final Team team = MGConstructorAPI.getInstance().getTeam();
    private final GameSessionManager gameSessionManager = MGConstructorAPI.getInstance().getGameManager();
    private final ArenaManager arenaManager = MGConstructorAPI.getInstance().getArenaManager();


    public void customJoinEvent(Player player) {
        gameSessionManager.clearStuffandHealth(player);
        List<Arena> arenaList = Duel.getInstance().getArenas.getArenaList();
        DuelAccount duelAccount = (DuelAccount) Main.getInstance().manipulation.getAccountFromMemory(Main.getInstance().localCacheManager, player.getUniqueId(), DuelAccount.class.getName());
        if (duelAccount != null) {
            if (arenaManager.getArenaByPlayer(duelAccount.getPlayer1UUID(), arenaList) == null) {
                arenaManager.lookForArena(this, arenaList, duelAccount.getGamemode(), duelAccount.getPlayer1UUID());
                arenaManager.lookForArena(this, arenaList, duelAccount.getGamemode(), duelAccount.getPlayer2UUID());
                Main.getInstance().manipulation.sendAccountToMemory(Main.getInstance().localCacheManager, duelAccount.getPlayer2UUID(), duelAccount, DuelAccount.class.getName());
            }
        }
    }

    @Override
    public void startCountDown(Arena arena) {
        if(arena.getWonRounds().isEmpty()) {
            for(UUID uuids : arena.getAlluuids()) {
                System.out.println("CountDown called");
                arena.getWonRounds().put(MGConstructorAPI.getInstance().getTeam().getTeamByUUID(uuids, (DuelArena) arena), 0);
            }
        }
        DuelsRunnable start = new DuelsRunnable((DuelArena) arena, Duel.getInstance());
        start.runTaskTimer(Duel.getInstance(), 20 * 2, 20);
    }

    @Override
    public String getPrefix(){
        return "§lDuel";
    }
    @Override
    public ChatColor getColor(){
        return ChatColor.GREEN;
    }

    public UUID findOpponent(DuelAccount duelAccount, Player p){
        if(!p.getUniqueId().equals(duelAccount.getPlayer1UUID())){
            return duelAccount.getPlayer1UUID();
        } else {
            return duelAccount.getPlayer2UUID();
        }
    }

    //MLGRUSH

    public void placingBedInTeamsLoc(DuelArena arena){
        if(arena.getMode().equalsIgnoreCase(AllNames.MLGRUSH.getName())) {
            if (arena.getGoalByTeam().get(ChatColor.BLUE).getBlock() != null) {
                Block blue_bed = arena.goalByTeam.get(ChatColor.BLUE).getBlock();
                BlockState bedFoot = blue_bed.getRelative(blue_bed.getFace(blue_bed)).getState();
                BlockState bedHead = bedFoot.getBlock().getRelative(BlockFace.SOUTH).getState();
                bedFoot.setType(Material.BED_BLOCK);
                bedHead.setType(Material.BED_BLOCK);
                bedFoot.setRawData((byte) 0x0);
                bedHead.setRawData((byte) 0x8);
                bedFoot.update(true, false);
                bedHead.update(true, true);
            }

//        BlockState bedFoot2 = arena.getRed_bed().getBlock().getRelative(arena.getRed_bed().getBlock().getFace(arena.getRed_bed().getBlock())).getState();
//        BlockState bedHead2 = bedFoot.getBlock().getRelative(BlockFace.SOUTH).getState();
            if (arena.getGoalByTeam().get(ChatColor.RED).getBlock() != null) {
                Block red_bed = arena.goalByTeam.get(ChatColor.RED).getBlock();
                BlockState bedHead2 = red_bed.getRelative(red_bed.getFace(red_bed)).getState();
                BlockState bedFoot2 = bedHead2.getBlock().getRelative(BlockFace.NORTH).getState();
                bedFoot2.setType(Material.BED_BLOCK);
                bedHead2.setType(Material.BED_BLOCK);
                bedFoot2.setRawData((byte) 0x0);
                bedHead2.setRawData((byte) 0x8);
                bedFoot2.update(true, false);
                bedHead2.update(true, true);
            }
        }
    }

    //---------------------------<MLGRUSH

    public void respawning(Arena arena, Player player){
        DuelArena duelArena = (DuelArena) arena;
        if (team.getSpecificTeam(duelArena, ChatColor.RED).getUuidList().contains(player.getUniqueId())) {
            player.teleport(duelArena.getSpawnByTeam().get(ChatColor.RED));
        }
        if (team.getSpecificTeam(duelArena, ChatColor.BLUE).getUuidList().contains(player.getUniqueId())) {
            player.teleport(duelArena.getSpawnByTeam().get(ChatColor.BLUE));
        }

        new GiveKitsUtils(duelArena, player);
    }

    public void playerQuits(Arena arena, Player player){
        List<Arena> arenaList = Duel.getInstance().getArenas.getArenaList();
        whenPlayerDisconnects(this, player, arena, arenaList);
    }

    public void breakOrPlace(Arena arena) {
        MGConstructorAPI.getInstance().getArenaManager().breakingPlacedBlocks(arena);
    }
}