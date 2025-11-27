import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public abstract class BaseRepository<T> {

    protected static final String STORAGE_DIR = "Storage";
    protected List<T> cache;
    protected long nextId = 1;
    protected String filePath;

    public BaseRepository(String fileName) {
        cache = new ArrayList<>();
        this.filePath = STORAGE_DIR + "/" + fileName;
        ensureStorageDirectoryExists();
        loadAllFromFile();
    }

    
    protected abstract String entityToLine(T entity);
    protected abstract T lineToEntity(String line) throws Exception;
    protected abstract Long getId(T entity);
    protected abstract void setId(T entity, Long id);

    
    public synchronized T save(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity не может быть null");
        }

        try {
            Long id = getId(entity);
            if (id == null || id <= 0) {
                setId(entity, generateNextId());
            }

            cache.removeIf(e -> getId(e).equals(getId(entity)));
            cache.add(entity);
            saveToFile();
            return entity;
        } catch (Exception e) {
            System.err.println("Ошибка при сохранении сущности: " + entity);
            e.printStackTrace();
            throw e;
        }
    }

    public Optional<T> findById(Long id) {
        if (id == null || id <= 0) return Optional.empty();
        return cache.stream().filter(e -> getId(e).equals(id)).findFirst();
    }

    public List<T> findAll() {
        return new ArrayList<>(cache);
    }

    public synchronized boolean deleteById(Long id) {
        if (id == null || id <= 0) return false;
        boolean removed = cache.removeIf(e -> getId(e).equals(id));
        if (removed) {
            try {
                saveToFile();
            } catch (Exception e) {
                System.err.println("Ошибка при удалении сущности с id=" + id);
                e.printStackTrace();
            }
        }
        return removed;
    }

    public synchronized void deleteAll() {
        cache.clear();
        try {
            saveToFile();
        } catch (Exception e) {
            System.err.println("Ошибка при удалении всех сущностей");
            e.printStackTrace();
        }
    }

    public long count() {
        return cache.size();
    }

    
    protected synchronized void loadAllFromFile() {
        cache.clear();
        File file = new File(filePath);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    try {
                        T entity = lineToEntity(line);
                        if (entity != null) {
                            cache.add(entity);
                            updateNextId(entity);
                        }
                    } catch (Exception e) {
                        System.err.println("Ошибка при парсинге строки: \"" + line + "\"");
                        e.printStackTrace();
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при загрузке файла: " + filePath);
            e.printStackTrace();
        }
    }

    
    protected synchronized void saveToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            for (T entity : cache) {
                try {
                    writer.write(entityToLine(entity));
                    writer.newLine();
                } catch (Exception e) {
                    System.err.println("Ошибка при сериализации сущности: " + entity);
                    e.printStackTrace();
                }
            }
        } catch (IOException e) {
            System.err.println("Ошибка при сохранении файла: " + filePath);
            e.printStackTrace();
        }
    }

    
    protected synchronized Long generateNextId() {
        return nextId++;
    }

    
    protected synchronized void updateNextId(T entity) {
        try {
            Long id = getId(entity);
            if (id != null && id >= nextId) {
                nextId = id + 1;
            }
        } catch (Exception e) {
            System.err.println("Ошибка при обновлении nextId для сущности: " + entity);
            e.printStackTrace();
        }
    }

    
    private void ensureStorageDirectoryExists() {
        File dir = new File(STORAGE_DIR);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            if (!created) {
                System.err.println("Не удалось создать директорию " + STORAGE_DIR);
            }
        }
    }
}
