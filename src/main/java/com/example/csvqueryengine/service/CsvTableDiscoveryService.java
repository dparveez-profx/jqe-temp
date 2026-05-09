package com.example.csvqueryengine.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Discovers CSV files in a configured folder.
 * Convention: filename (without extension) becomes the table name.
 */
@Service
public class CsvTableDiscoveryService {

    private final Path csvFolder;
    private final Map<String, Path> discoveredTables = new ConcurrentHashMap<>();

    public CsvTableDiscoveryService(
            @Value("${csv.query-engine.data-folder:./data/csvs}") String folderPath) {
        this.csvFolder = Path.of(folderPath);
        discover();
    }

    /**
     * Discover CSV files in the folder.
     * Called on startup; can be called again to refresh.
     */
    public void discover() {
        discoveredTables.clear();
        scanFolder();
    }

    /**
     * Refresh discovery without clearing existing entries.
     * Useful for picking up new files added after startup.
     */
    public void refresh() {
        scanFolder();
    }

    private void scanFolder() {
        if (!Files.isDirectory(csvFolder)) {
            return; // Folder doesn't exist, no CSVs
        }
        try (Stream<Path> paths = Files.list(csvFolder)) {
            Map<String, Path> csvs = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".csv"))
                    .collect(Collectors.toMap(
                            p -> normalizeTableName(stripExtension(p.getFileName().toString())),
                            p -> p,
                            (existing, replacement) -> replacement // last wins
                    ));
            discoveredTables.putAll(csvs);
        } catch (IOException e) {
            // Log or ignore; discovery failure shouldn't crash the app
        }
    }

    /**
     * Check if a table name corresponds to a discovered CSV.
     */
    public boolean hasTable(String tableName) {
        return discoveredTables.containsKey(normalizeTableName(tableName));
    }

    /**
     * Get the path to the CSV file for a table name.
     */
    public Path getCsvPath(String tableName) {
        return discoveredTables.get(normalizeTableName(tableName));
    }

    /**
     * Get all discovered table names.
     */
    public java.util.Set<String> getDiscoveredTables() {
        return Collections.unmodifiableSet(discoveredTables.keySet());
    }

    /**
     * Get all discovered tables with their paths.
     */
    public Map<String, Path> getAllDiscovered() {
        return Collections.unmodifiableMap(discoveredTables);
    }

    private String stripExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    private String normalizeTableName(String name) {
        // Normalize to lowercase, replace spaces/hyphens with underscores
        return name.toLowerCase()
                .replaceAll("[\\s\\-]+", "_")
                .replaceAll("[^a-z0-9_]", "")
                .trim();
    }
}
