package com.usk.duels;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Foto de uma arena: o bloco de cada posição (paleta + índice), o conteúdo dos containers e as
 * entidades que já estavam lá (decoração). Vai para disco comprimida, então sobrevive a
 * reinício.
 */
final class ArenaSnapshot {
  private static final int MAGIC = 0x55534B41; // "USKA"
  private static final int VERSION = 1;

  final Cuboid region;
  final String[] palette;
  final int[] data;
  /** índice do bloco -> itens de cada slot (vazio = array de tamanho 0). */
  final Map<Integer, byte[][]> containers;
  final Set<UUID> baselineEntities;

  /** Paleta já convertida em BlockData; só existe depois de {@link #parse()} na thread principal. */
  BlockData[] parsed;
  /**
   * Cópia dos block entities (placas, banners, cabeças, containers...) tirada com a arena limpa.
   * Fica só em memória: é recapturada no começo da primeira partida depois de um reinício.
   */
  Map<Integer, BlockState> tileStates;

  ArenaSnapshot(Cuboid region, String[] palette, int[] data, Map<Integer, byte[][]> containers, Set<UUID> baseline) {
    this.region = region;
    this.palette = palette;
    this.data = data;
    this.containers = containers;
    this.baselineEntities = baseline;
  }

  int index(int x, int y, int z) {
    return ((y - region.minY()) * region.sizeZ() + (z - region.minZ())) * region.sizeX() + (x - region.minX());
  }

  int xOf(int idx) {
    return region.minX() + idx % region.sizeX();
  }

  int zOf(int idx) {
    return region.minZ() + (idx / region.sizeX()) % region.sizeZ();
  }

  int yOf(int idx) {
    return region.minY() + idx / (region.sizeX() * region.sizeZ());
  }

  /** Converte a paleta. Thread principal. */
  void parse() {
    BlockData[] out = new BlockData[palette.length];
    for (int i = 0; i < palette.length; i++) {
      try {
        out[i] = Bukkit.createBlockData(palette[i]);
      } catch (IllegalArgumentException ex) {
        // Bloco que não existe mais nesta versão: vira ar, em vez de quebrar a arena inteira.
        out[i] = Material.AIR.createBlockData();
      }
    }
    parsed = out;
  }

  /** Captura os block entities da região como estão agora. Thread principal, chunks carregados. */
  void captureTileStates() {
    World w = region.bukkitWorld();
    if (w == null) return;
    Map<Integer, BlockState> states = new HashMap<>();
    for (int cx = region.minX() >> 4; cx <= region.maxX() >> 4; cx++) {
      for (int cz = region.minZ() >> 4; cz <= region.maxZ() >> 4; cz++) {
        for (BlockState st : w.getChunkAt(cx, cz).getTileEntities()) {
          if (region.contains(st.getBlock())) states.put(index(st.getX(), st.getY(), st.getZ()), st);
        }
      }
    }
    tileStates = states;
  }

  // ---------------------------------------------------------------- captura

  /**
   * Fotografa a região. A leitura dos chunks é na thread principal; montar a paleta e gravar o
   * arquivo é fora dela. {@code done} e {@code fail} rodam na thread principal.
   */
  static void capture(UskDuels plugin, Cuboid region, File file, Consumer<ArenaSnapshot> done, Consumer<String> fail) {
    World w = region.bukkitWorld();
    if (w == null) {
      fail.accept("mundo " + region.world() + " não está carregado");
      return;
    }
    Map<Long, ChunkSnapshot> chunks = new HashMap<>();
    Map<Integer, BlockState> tiles = new HashMap<>();
    Map<Integer, byte[][]> containers = new HashMap<>();
    ArenaSnapshot shape = new ArenaSnapshot(region, new String[0], new int[0], Map.of(), Set.of());
    for (int cx = region.minX() >> 4; cx <= region.maxX() >> 4; cx++) {
      for (int cz = region.minZ() >> 4; cz <= region.maxZ() >> 4; cz++) {
        Chunk c = w.getChunkAt(cx, cz);
        chunks.put(key(cx, cz), c.getChunkSnapshot(false, false, false));
        for (BlockState st : c.getTileEntities()) {
          if (!region.contains(st.getBlock())) continue;
          int idx = shape.index(st.getX(), st.getY(), st.getZ());
          tiles.put(idx, st);
          if (st instanceof Container ct) containers.put(idx, serialize(ct.getSnapshotInventory().getContents()));
        }
      }
    }
    Set<UUID> baseline = new HashSet<>();
    for (Entity e : w.getNearbyEntities(region.box())) {
      if (!(e instanceof Player)) baseline.add(e.getUniqueId());
    }

    Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
      try {
        Map<String, Integer> paletteIdx = new LinkedHashMap<>();
        int[] data = new int[(int) region.volume()];
        for (int y = region.minY(); y <= region.maxY(); y++) {
          for (int z = region.minZ(); z <= region.maxZ(); z++) {
            for (int x = region.minX(); x <= region.maxX(); x++) {
              ChunkSnapshot cs = chunks.get(key(x >> 4, z >> 4));
              String s = cs.getBlockData(x & 15, y, z & 15).getAsString();
              Integer id = paletteIdx.get(s);
              if (id == null) {
                id = paletteIdx.size();
                paletteIdx.put(s, id);
              }
              data[shape.index(x, y, z)] = id;
            }
          }
        }
        ArenaSnapshot snap = new ArenaSnapshot(
            region, paletteIdx.keySet().toArray(new String[0]), data, containers, baseline);
        snap.save(file);
        Bukkit.getScheduler().runTask(plugin, () -> {
          snap.parse();
          snap.tileStates = tiles;
          done.accept(snap);
        });
      } catch (Exception ex) {
        plugin.getLogger().severe("Falha ao salvar snapshot: " + ex);
        Bukkit.getScheduler().runTask(plugin, () -> fail.accept(ex.getMessage()));
      }
    });
  }

  static long key(int cx, int cz) {
    return ((long) cx << 32) ^ (cz & 0xffffffffL);
  }

  static byte[][] serialize(ItemStack[] items) {
    byte[][] out = new byte[items.length][];
    for (int i = 0; i < items.length; i++) {
      ItemStack it = items[i];
      out[i] = (it == null || it.getType().isAir()) ? new byte[0] : it.serializeAsBytes();
    }
    return out;
  }

  static ItemStack[] deserialize(byte[][] raw) {
    ItemStack[] out = new ItemStack[raw.length];
    for (int i = 0; i < raw.length; i++) out[i] = raw[i].length == 0 ? null : ItemStack.deserializeBytes(raw[i]);
    return out;
  }

  // ---------------------------------------------------------------- arquivo

  void save(File file) throws IOException {
    File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
    file.getParentFile().mkdirs();
    try (DataOutputStream out = new DataOutputStream(
        new BufferedOutputStream(new GZIPOutputStream(new FileOutputStream(tmp))))) {
      out.writeInt(MAGIC);
      out.writeInt(VERSION);
      out.writeUTF(region.world());
      out.writeInt(region.minX());
      out.writeInt(region.minY());
      out.writeInt(region.minZ());
      out.writeInt(region.maxX());
      out.writeInt(region.maxY());
      out.writeInt(region.maxZ());
      out.writeInt(palette.length);
      for (String s : palette) out.writeUTF(s);
      out.writeInt(data.length);
      for (int v : data) out.writeInt(v);
      out.writeInt(containers.size());
      for (Map.Entry<Integer, byte[][]> e : containers.entrySet()) {
        out.writeInt(e.getKey());
        out.writeInt(e.getValue().length);
        for (byte[] b : e.getValue()) {
          out.writeInt(b.length);
          out.write(b);
        }
      }
      out.writeInt(baselineEntities.size());
      for (UUID u : baselineEntities) {
        out.writeLong(u.getMostSignificantBits());
        out.writeLong(u.getLeastSignificantBits());
      }
    }
    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }

  static ArenaSnapshot load(File file) throws IOException {
    try (DataInputStream in = new DataInputStream(
        new BufferedInputStream(new GZIPInputStream(new FileInputStream(file))))) {
      if (in.readInt() != MAGIC) throw new IOException("arquivo não é um snapshot do UskDuels");
      int version = in.readInt();
      if (version != VERSION) throw new IOException("versão de snapshot desconhecida: " + version);
      Cuboid region = new Cuboid(in.readUTF(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt());
      String[] palette = new String[in.readInt()];
      for (int i = 0; i < palette.length; i++) palette[i] = in.readUTF();
      int[] data = new int[in.readInt()];
      if (data.length != region.volume()) throw new IOException("tamanho do snapshot não bate com a região");
      for (int i = 0; i < data.length; i++) {
        data[i] = in.readInt();
        if (data[i] < 0 || data[i] >= palette.length) throw new IOException("snapshot corrompido");
      }
      int nc = in.readInt();
      Map<Integer, byte[][]> containers = new HashMap<>();
      for (int i = 0; i < nc; i++) {
        int idx = in.readInt();
        byte[][] slots = new byte[in.readInt()][];
        for (int s = 0; s < slots.length; s++) {
          slots[s] = new byte[in.readInt()];
          in.readFully(slots[s]);
        }
        containers.put(idx, slots);
      }
      int ne = in.readInt();
      Set<UUID> baseline = new HashSet<>();
      for (int i = 0; i < ne; i++) baseline.add(new UUID(in.readLong(), in.readLong()));
      return new ArenaSnapshot(region, palette, data, containers, baseline);
    }
  }

  /** Lista de índices cujos blocos diferem do snapshot (para regenerar só o que mudou). */
  List<Integer> diff(Map<Long, ChunkSnapshot> chunks) {
    List<Integer> changed = new ArrayList<>();
    for (int y = region.minY(); y <= region.maxY(); y++) {
      for (int z = region.minZ(); z <= region.maxZ(); z++) {
        for (int x = region.minX(); x <= region.maxX(); x++) {
          int idx = index(x, y, z);
          BlockData cur = chunks.get(key(x >> 4, z >> 4)).getBlockData(x & 15, y, z & 15);
          if (!cur.equals(parsed[data[idx]])) changed.add(idx);
        }
      }
    }
    return changed;
  }
}
