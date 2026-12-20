package fr.pandamcbe.duel.arenas;

import fr.pandamcbe.commons.ProfilAccount;
import fr.pandamcbe.commons.StatsAccount;
import fr.pandamcbe.duel.Duel;
import fr.pandamcbe.mGConstructorAPI.MGConstructorAPI;
import fr.pandamcbe.mGConstructorAPI.Team;
import fr.pandamcbe.mGConstructorAPI.arenas.Arena;
import fr.pandamcbe.mGConstructorAPI.arenas.TeamArena;
import fr.pandamcbe.mGConstructorAPI.managers.GameSessionManager;
import fr.pandamcbe.mGConstructorAPI.managers.WaitingRoom;
import fr.pandamcbe.mgapi.Main;
import fr.pandamcbe.mgapi.core.localmemory.DirtyManager;
import fr.pandamcbe.mgapi.core.localmemory.MemAccountsManipulation;
import fr.pandamcbe.mgapi.serverutilapi.enums_strings.AccountType;
import fr.pandamcbe.mgapi.serverutilapi.enums_strings.AllNames;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class DuelArena extends TeamArena {

    public DuelArena(String duelMode, Location MiddleSpawnLoc, String name, Integer maxRounds, Integer maxPlayers, Integer minPlayers, Integer totalTeams) {
//        this.locations = new ArrayList<>();
        this.mode = duelMode;
        this.name = name;
        this.maxRounds = maxRounds;
        this.spawnByTeam = new HashMap<>();
        this.goalByTeam = new HashMap<>();
        this.maxPlayersAllowed = maxPlayers;
        this.minimumPlayers = minPlayers;
        this.totalTeams = totalTeams;
        this.middlespawn = MiddleSpawnLoc;
        this.waitingRoom = new WaitingRoom();
        this.teams = new ArrayList<>();
        restart();
    }

    private final String serverName = AllNames.DUELS.getName();
    private final GameSessionManager gameSessionManager = MGConstructorAPI.getInstance().getGameManager();
    private final DuelArenaManager duelArenaManager = Duel.getInstance().getArenaManager();
    private final DirtyManager dirtyManager = new DirtyManager();
    private final MemAccountsManipulation memoryProvider = Main.getInstance().manipulation;
//MLGRUSH ------------>

    public void onSwitchingRound(Arena arena, Player winner) {
        DuelArenaManager arenaManager = Duel.getInstance().getArenaManager();
        User user = Duel.getInstance().luckPerms.getPlayerAdapter(Player.class).getUser(winner);

        for (UUID uuid : arena.getAlluuids()) {
            Player pls = Bukkit.getPlayer(uuid);
            pls.sendMessage(arenaManager.getColor() + "§l" + arenaManager.getPrefix() + " > §r" + user.getCachedData().getMetaData().getPrefix() + " " + winner.getName() + " §3Remporte la manche !");
        }
    }

    public void prepareNextRound(TeamArena teamArena) {
        int highestPointsAmount = (int) gameSessionManager.getHighestPointsTeam(teamArena.getTeams(), false);
        List<Team> highestPointsTeam = teamArena.getTeams().stream().filter(team -> team.getPoints().equals(highestPointsAmount)).collect(Collectors.toList());
        gameSessionManager.nextRoundTeam(duelArenaManager, teamArena, highestPointsTeam, Main.getInstance().localCacheManager, 5, 1);
        Duel.getInstance().getArenaManager().placingBedInTeamsLoc((DuelArena) teamArena);
        duelArenaManager.breakOrPlace(teamArena);
    }

    public void customWinEvent(Object o) {
        Team team = (Team) o;
        DuelArena arena = (DuelArena) MGConstructorAPI.getInstance().getArenaManager().getArenaByPlayer(team.getUuidList().getFirst(), Duel.getInstance().getArenas.getArenaList());
        if (arena.getAlluuids().size() == 2) {
            for(UUID winnerUUID : team.getUuidList()) {
                Player winner = Bukkit.getPlayer(winnerUUID);
                StatsAccount fastStats = Duel.getInstance().gameSessionStats.get(winnerUUID);
                fastStats.setKills(fastStats.getKills() + 1);
                Main.getInstance().gameMechanics.applyKillStreak(fastStats, winner, "§a§lDuel > §l");

                applyStatsWinner(arena, winner, 10, 1, 1, 2);

            }

            for (UUID uuid : arena.getAlluuids()) {
                Player pls = Bukkit.getPlayer(uuid);
                pls.sendMessage(duelArenaManager.getColor()+ "§lDuel > §l" + "§l§r" + team.getColor()+team.getString() + " §b§lRemporte le duel ! §6§lGG");
//                pls.sendMessage("§a§lDuel > §l§3Une nouvelle partie va débuter dans 10s !");
            }
            gameSessionManager.checkWinCoreTeam(duelArenaManager, team, Duel.getInstance().getArenas.getArenaList());
        }
    }

    public void applyStatsWinner(DuelArena arena, Player winner, int coins, int wins, int kills, int elos){
        StatsAccount statsAccount = (StatsAccount) memoryProvider.getStatsAccount(Main.getInstance().localCacheManager, winner.getUniqueId(), AccountType.statsKey(serverName));
        ProfilAccount profilAccount = (ProfilAccount) memoryProvider.getProfilAccount(Main.getInstance().localCacheManager, winner.getUniqueId(), AccountType.PROFIL.getKeyPrefix());
        profilAccount.setCoins(profilAccount.getCoins() + coins);
        if (arena.getMode().equalsIgnoreCase(AllNames.MLGRUSH.getName())) {
            statsAccount.setWins(statsAccount.getWins() + wins);
            winner.sendMessage("§7§l+ §b§l"+wins+" win !");
        } else statsAccount.setKills(statsAccount.getKills() + kills);
        statsAccount.setElos(statsAccount.getElos() + elos);
        statsAccount.setKillstreaks(statsAccount.getKillstreaks() + Duel.getInstance().gameSessionStats.get(winner.getUniqueId()).getKillstreaks());
        dirtyManager.markDirty(winner.getUniqueId(), AccountType.statsKey(serverName),statsAccount);
        dirtyManager.markDirty(winner.getUniqueId(), AccountType.PROFIL.getKeyPrefix(), profilAccount);
        winner.sendMessage("§7§l+ §d§l"+elos+" elos !");
        winner.sendMessage("§7§l+ §6§l"+coins+" coins !");
    }
    
    public void eliminate(Player victim, List<Arena> list) {
        StatsAccount statsAccount = (StatsAccount) memoryProvider.getStatsAccount(Main.getInstance().localCacheManager, victim.getUniqueId(), AccountType.statsKey(serverName));
        statsAccount.setElos(statsAccount.getElos() - 1);
        dirtyManager.markDirty(victim.getUniqueId(), AccountType.statsKey(serverName), statsAccount);
        victim.sendMessage("§7§l- §d§l1 elo !");
        gameSessionManager.eliminateTeam(duelArenaManager, victim.getUniqueId(), list);
    }
}
