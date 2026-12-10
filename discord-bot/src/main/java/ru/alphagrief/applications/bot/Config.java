package ru.alphagrief.applications.bot;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public final class Config {
    public static Properties load() throws IOException {
        Path path = Path.of("config.yml");
        if (!Files.exists(path)) {
            try (InputStream in = Config.class.getResourceAsStream("/config.yml")) {
                if (in == null) throw new FileNotFoundException("config.yml");
                Files.copy(in, path);
            }
        }
        Properties p = new Properties();
        try (BufferedReader r = Files.newBufferedReader(path)) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int i = line.indexOf(':');
                if (i < 1) continue;
                String key = line.substring(0,i).trim();
                String value = line.substring(i+1).trim().replaceAll("^['\\\"]|['\\\"]$", "");
                p.setProperty(key,value);
            }
        }
        return p;
    }
}