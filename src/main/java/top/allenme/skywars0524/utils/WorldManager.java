package top.allenme.skywars0524.utils;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import top.allenme.skywars0524.Main;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class WorldManager {
    private final Main plugin;

    public WorldManager(Main plugin) {
        this.plugin = plugin;
    }

    /**
     * 保存世界為ZIP文件
     * 關鍵修正：使用競技場名稱作為 ZIP 內的資料夾名稱
     */
    public boolean saveWorldAsZip(String worldName, File zipFile) {
        try {
            File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
            if (!worldFolder.exists()) {
                plugin.getLogger().warning("世界資料夾不存在: " + worldName);
                return false;
            }

            // 確保父目錄存在
            if (!zipFile.getParentFile().exists()) {
                zipFile.getParentFile().mkdirs();
            }

            // 獲取競技場名稱（從 ZIP 文件名推斷）
            String arenaName = zipFile.getName().replace(".zip", "");

            plugin.getLogger().info("§6開始打包世界: " + worldName + " -> " + arenaName);

            // 創建ZIP
            try (FileOutputStream fos = new FileOutputStream(zipFile);
                 ZipOutputStream zos = new ZipOutputStream(fos)) {

                // 使用競技場名稱而不是原世界名稱
                zipFolder(worldFolder, arenaName, zos);
            }

            plugin.getLogger().info("§a成功保存世界: " + worldName + " -> " + zipFile.getName());
            return true;

        } catch (IOException e) {
            plugin.getLogger().severe("§c保存世界失敗: " + worldName);
            e.printStackTrace();
            return false;
        }
    }

    private void zipFolder(File folder, String parentFolder, ZipOutputStream zos) throws IOException {
        File[] files = folder.listFiles();
        if (files == null) return;

        for (File file : files) {
            String fileName = file.getName();

            // 跳過不需要的文件
            if (fileName.equals("session.lock") ||
                    fileName.equals("uid.dat") ||
                    fileName.equals("players") ||
                    fileName.equals("playerdata") ||
                    fileName.equals("stats")) {
                continue;
            }

            if (file.isDirectory()) {
                zipFolder(file, parentFolder + "/" + file.getName(), zos);
            } else {
                try (FileInputStream fis = new FileInputStream(file)) {
                    ZipEntry zipEntry = new ZipEntry(parentFolder + "/" + file.getName());
                    zos.putNextEntry(zipEntry);

                    byte[] buffer = new byte[4096];
                    int length;
                    while ((length = fis.read(buffer)) > 0) {
                        zos.write(buffer, 0, length);
                    }
                    zos.closeEntry();
                }
            }
        }
    }

    /**
     * 從ZIP解壓縮世界
     * 關鍵修正：自動處理世界資料夾重命名
     */
    public boolean unzipWorld(File zipFile, String targetWorldName) {
        try {
            File worldContainer = Bukkit.getWorldContainer();
            File tempExtractFolder = new File(worldContainer, "_temp_extract_" + System.currentTimeMillis());

            plugin.getLogger().info("§6開始解壓縮: " + zipFile.getName());
            plugin.getLogger().info("§6目標世界名稱: " + targetWorldName);

            // 步驟1: 解壓到臨時資料夾
            String extractedFolderName = null;

            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    // 跳過 session.lock
                    if (entry.getName().endsWith("session.lock")) {
                        zis.closeEntry();
                        continue;
                    }

                    // 記錄第一層資料夾名稱（ZIP 內的世界資料夾名稱）
                    if (extractedFolderName == null && entry.getName().contains("/")) {
                        extractedFolderName = entry.getName().split("/")[0];
                    }

                    File newFile = new File(tempExtractFolder, entry.getName());

                    if (entry.isDirectory()) {
                        newFile.mkdirs();
                    } else {
                        new File(newFile.getParent()).mkdirs();

                        try (FileOutputStream fos = new FileOutputStream(newFile)) {
                            byte[] buffer = new byte[4096];
                            int length;
                            while ((length = zis.read(buffer)) > 0) {
                                fos.write(buffer, 0, length);
                            }
                        }
                    }
                    zis.closeEntry();
                }
            }

            if (extractedFolderName == null) {
                plugin.getLogger().severe("§c無法識別 ZIP 內的世界資料夾!");
                deleteFolder(tempExtractFolder);
                return false;
            }

            plugin.getLogger().info("§6ZIP 內的資料夾名稱: " + extractedFolderName);

            // 步驟2: 重命名世界資料夾
            File extractedWorldFolder = new File(tempExtractFolder, extractedFolderName);
            File targetWorldFolder = new File(worldContainer, targetWorldName);

            // 如果目標資料夾已存在，先刪除
            if (targetWorldFolder.exists()) {
                plugin.getLogger().warning("§c目標資料夾已存在，將被刪除: " + targetWorldName);
                deleteFolder(targetWorldFolder);
            }

            // 重命名/移動資料夾
            if (!extractedFolderName.equals(targetWorldName)) {
                plugin.getLogger().info("§6重命名資料夾: " + extractedFolderName + " -> " + targetWorldName);

                boolean renamed = extractedWorldFolder.renameTo(targetWorldFolder);
                if (!renamed) {
                    // 如果重命名失敗，嘗試複製
                    plugin.getLogger().warning("§c重命名失敗，嘗試複製資料夾...");
                    copyFolder(extractedWorldFolder, targetWorldFolder);
                    deleteFolder(extractedWorldFolder);
                }
            } else {
                // 名稱相同，直接移動
                extractedWorldFolder.renameTo(targetWorldFolder);
            }

            // 步驟3: 清理臨時資料夾
            deleteFolder(tempExtractFolder);

            plugin.getLogger().info("§a成功解壓縮世界: " + zipFile.getName() + " -> " + targetWorldName);
            return true;

        } catch (IOException e) {
            plugin.getLogger().severe("§c解壓縮世界失敗: " + zipFile.getName());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 複製資料夾（當重命名失敗時使用）
     */
    private void copyFolder(File source, File destination) throws IOException {
        if (source.isDirectory()) {
            if (!destination.exists()) {
                destination.mkdirs();
            }

            String[] files = source.list();
            if (files != null) {
                for (String file : files) {
                    File srcFile = new File(source, file);
                    File destFile = new File(destination, file);
                    copyFolder(srcFile, destFile);
                }
            }
        } else {
            Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * 卸載世界
     */
    public boolean unloadWorld(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            plugin.getLogger().info("世界已經卸載: " + worldName);
            return true;
        }

        // 強制踢出所有玩家（多次嘗試）
        for (int attempt = 1; attempt <= 3; attempt++) {
            List<Player> playersInWorld = new ArrayList<>(world.getPlayers());

            if (playersInWorld.isEmpty()) {
                break;
            }

            plugin.getLogger().warning("§c[嘗試 " + attempt + "/3] 世界 " + worldName + " 中仍有 " + playersInWorld.size() + " 名玩家!");

            for (Player player : playersInWorld) {
                if (attempt <= 2) {
                    plugin.getLogger().warning("§c嘗試傳送玩家: " + player.getName());
                    plugin.getLobbyManager().teleportToLobby(player);
                } else {
                    plugin.getLogger().severe("§c強制踢出玩家: " + player.getName());
                    player.kickPlayer("§c地圖重置中，請重新加入伺服器!");
                }
            }

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        try {
            if (!world.getPlayers().isEmpty()) {
                plugin.getLogger().severe("§c無法卸載世界 " + worldName + ": 仍有玩家在世界中!");
                return false;
            }

            plugin.getLogger().info("§e正在卸載世界 (不保存): " + worldName);

            boolean success = Bukkit.unloadWorld(world, false);

            if (success) {
                plugin.getLogger().info("§a成功卸載世界: " + worldName);

                File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
                File sessionLock = new File(worldFolder, "session.lock");
                if (sessionLock.exists()) {
                    sessionLock.delete();
                    plugin.getLogger().info("已刪除 session.lock: " + worldName);
                }
            } else {
                plugin.getLogger().warning("§c卸載世界失敗: " + worldName);
            }

            return success;
        } catch (Exception e) {
            plugin.getLogger().severe("§c卸載世界時發生錯誤: " + worldName);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 刪除世界資料夾
     */
    public boolean deleteWorld(String worldName) {
        File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
        if (!worldFolder.exists()) {
            return true;
        }

        try {
            File sessionLock = new File(worldFolder, "session.lock");
            if (sessionLock.exists()) {
                sessionLock.delete();
            }

            deleteFolder(worldFolder);
            plugin.getLogger().info("§a成功刪除世界資料夾: " + worldName);
            return true;
        } catch (Exception e) {
            plugin.getLogger().severe("§c刪除世界資料夾失敗: " + worldName);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 刪除資料夾（遞迴）
     */
    private void deleteFolder(File folder) {
        if (!folder.exists()) return;

        if (folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.getName().equals("session.lock")) {
                        file.delete();
                        continue;
                    }
                    deleteFolder(file);
                }
            }
        }

        int attempts = 0;
        while (folder.exists() && attempts < 3) {
            if (folder.delete()) {
                break;
            }
            attempts++;
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 載入世界
     */
    public World loadWorld(String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            plugin.getLogger().info("世界已經載入: " + worldName);
            return world;
        }

        File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
        if (!worldFolder.exists()) {
            plugin.getLogger().severe("§c世界資料夾不存在: " + worldName);
            return null;
        }

        File sessionLock = new File(worldFolder, "session.lock");
        if (sessionLock.exists()) {
            sessionLock.delete();
            plugin.getLogger().info("刪除舊的 session.lock: " + worldName);
        }

        WorldCreator creator = new WorldCreator(worldName);
        world = Bukkit.createWorld(creator);

        if (world != null) {
            plugin.getLogger().info("§a成功載入世界: " + worldName);
        } else {
            plugin.getLogger().warning("§c載入世界失敗: " + worldName);
        }

        return world;
    }

    /**
     * 強制清理世界的session.lock
     */
    public void forceCleanSessionLock(String worldName) {
        File worldFolder = new File(Bukkit.getWorldContainer(), worldName);
        File sessionLock = new File(worldFolder, "session.lock");

        if (sessionLock.exists()) {
            boolean deleted = sessionLock.delete();
            if (deleted) {
                plugin.getLogger().info("已清理 session.lock: " + worldName);
            } else {
                plugin.getLogger().warning("無法刪除 session.lock: " + worldName);
            }
        }
    }
}
