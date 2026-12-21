package com.example.crawler.benchmark;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * ДЗ №9: Сравнение трёх подходов к работе с файлами в Java
 * - RandomAccessFile
 * - FileChannel + ByteBuffer
 * - Memory-mapped file (MappedByteBuffer)
 */
public class FileBenchmark {

    private static final String DATA_DIR = "D:\\crawler\\benchmark_data";
    private static final String RAF_FILE = DATA_DIR + "\\raf_data.bin";
    private static final String FC_FILE = DATA_DIR + "\\fc_data.bin";
    private static final String MMAP_FILE = DATA_DIR + "\\mmap_data.bin";
    private static final String RANDOM_ACCESS_FILE = DATA_DIR + "\\raf_random.bin";

    private static final int[] SIZES = {10_000, 50_000, 100_000};
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Структура одной записи (фиксированный размер для RandomAccessFile):
    // sourceUrl: 100 байт (UTF-8, дополнен пробелами)
    // contactType: 10 байт
    // contactValue: 200 байт
    // foundAt: 20 байт (ISO-формат)
    // Итого: 330 байт на запись
    private static final int RECORD_SIZE = 330;

    public static void main(String[] args) throws Exception {
        // Создаём папку
        Files.createDirectories(Paths.get(DATA_DIR));

        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  ДЗ №9: Benchmark работы с файлами в Java");
        System.out.println("═══════════════════════════════════════════════════\n");

        // Генерируем тестовые данные
        List<String[]> testData = generateTestData(100_000);
        System.out.println(" Сгенерировано " + testData.size() + " записей\n");

        // ===== ЗАПИСЬ =====
        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  ЗАПИСЬ");
        System.out.println("═══════════════════════════════════════════════════\n");

        for (int size : SIZES) {
            List<String[]> subset = testData.subList(0, size);
            System.out.println("--- Запись " + size + " записей ---");

            long rafTime = benchmarkRafWrite(subset);
            long fcTime = benchmarkFcWrite(subset);
            long mmapTime = benchmarkMmapWrite(subset);

            System.out.printf("  RandomAccessFile:  %,d мс%n", rafTime);
            System.out.printf("  FileChannel:       %,d мс%n", fcTime);
            System.out.printf("  MappedByteBuffer:  %,d мс%n", mmapTime);
            System.out.println();
        }

        // ===== ПОСЛЕДОВАТЕЛЬНОЕ ЧТЕНИЕ =====
        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  ПОСЛЕДОВАТЕЛЬНОЕ ЧТЕНИЕ");
        System.out.println("═══════════════════════════════════════════════════\n");

        for (int size : SIZES) {
            System.out.println("--- Чтение " + size + " записей ---");

            long rafTime = benchmarkRafReadSequential(RAF_FILE, size);
            long fcTime = benchmarkFcReadSequential(FC_FILE, size);
            long mmapTime = benchmarkMmapReadSequential(MMAP_FILE, size);

            System.out.printf("  RandomAccessFile:  %,d мс%n", rafTime);
            System.out.printf("  FileChannel:       %,d мс%n", fcTime);
            System.out.printf("  MappedByteBuffer:  %,d мс%n", mmapTime);
            System.out.println();
        }

        // ===== СЛУЧАЙНОЕ ЧТЕНИЕ (только RAF и MMAP) =====
        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  СЛУЧАЙНОЕ ЧТЕНИЕ (1000 случайных записей)");
        System.out.println("═══════════════════════════════════════════════════\n");

        for (int size : SIZES) {
            System.out.println("--- Случайное чтение из " + size + " записей ---");

            Random random = new Random(42); // фиксированный seed для воспроизводимости
            int[] randomIndices = random.ints(1000, 0, size).toArray();

            long rafTime = benchmarkRafReadRandom(RANDOM_ACCESS_FILE, randomIndices);
            long mmapTime = benchmarkMmapReadRandom(MMAP_FILE, randomIndices);

            System.out.printf("  RandomAccessFile:  %,d мс%n", rafTime);
            System.out.printf("  MappedByteBuffer:  %,d мс%n", mmapTime);
            System.out.println();
        }

        // ===== ПОТРЕБЛЕНИЕ ПАМЯТИ =====
        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  ПОТРЕБЛЕНИЕ ПАМЯТИ");
        System.out.println("═══════════════════════════════════════════════════\n");

        benchmarkMemory();

        System.out.println("═══════════════════════════════════════════════════");
        System.out.println("  ГОТОВО");
        System.out.println("═══════════════════════════════════════════════════");
    }

    // ===== ГЕНЕРАЦИЯ ТЕСТОВЫХ ДАННЫХ =====
    private static List<String[]> generateTestData(int count) {
        List<String[]> data = new ArrayList<>(count);
        Random random = new Random(123);
        String[] types = {"EMAIL", "PHONE"};

        for (int i = 0; i < count; i++) {
            String url = "http://example.com/page/" + (i % 1000);
            String type = types[i % 2];
            String value;
            if (type.equals("EMAIL")) {
                value = "user" + i + "@example.com";
            } else {
                value = "+7" + String.format("%010d", random.nextInt(10_000_000_00));
            }
            String foundAt = LocalDateTime.now().minusHours(i).format(FMT);
            data.add(new String[]{url, type, value, foundAt});
        }
        return data;
    }

    // ===== УТИЛИТЫ =====
    private static byte[] padRight(String s, int length) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        if (bytes.length >= length) {
            byte[] result = new byte[length];
            System.arraycopy(bytes, 0, result, 0, length);
            return result;
        }
        byte[] result = new byte[length];
        System.arraycopy(bytes, 0, result, 0, bytes.length);
        return result;
    }

    private static byte[] encodeRecord(String[] record) {
        ByteBuffer buf = ByteBuffer.allocate(RECORD_SIZE);
        buf.put(padRight(record[0], 100));  // sourceUrl
        buf.put(padRight(record[1], 10));   // contactType
        buf.put(padRight(record[2], 200));  // contactValue
        buf.put(padRight(record[3], 20));   // foundAt
        return buf.array();
    }

    private static long getUsedMemoryMb() {
        Runtime rt = Runtime.getRuntime();
        return (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
    }

    /**
     * Принудительно освобождает memory-mapped буфер.
     * На Windows файл нельзя удалить, пока маппинг активен.
     */
    private static void unmap(MappedByteBuffer buffer) {
        if (buffer == null) return;
        try {
            java.lang.reflect.Method cleanerMethod = buffer.getClass().getMethod("cleaner");
            cleanerMethod.setAccessible(true);
            Object cleaner = cleanerMethod.invoke(buffer);
            if (cleaner != null) {
                java.lang.reflect.Method cleanMethod = cleaner.getClass().getMethod("clean");
                cleanMethod.setAccessible(true);
                cleanMethod.invoke(cleaner);
            }
        } catch (Exception e) {
            // Fallback: пробуем через Unsafe
            try {
                java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                sun.misc.Unsafe unsafe = (sun.misc.Unsafe) f.get(null);
                unsafe.invokeCleaner(buffer);
            } catch (Exception ex) {
                System.gc();
            }
        }
    }

    // ===== RANDOMACCESSFILE: ЗАПИСЬ =====
    private static long benchmarkRafWrite(List<String[]> data) throws IOException {
        File file = new File(RAF_FILE);

        long start = System.nanoTime();
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            raf.setLength(0); // очищаем файл без удаления
            for (String[] record : data) {
                raf.write(padRight(record[0], 100));
                raf.write(padRight(record[1], 10));
                raf.write(padRight(record[2], 200));
                raf.write(padRight(record[3], 20));
            }
            raf.getFD().sync();
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== RANDOMACCESSFILE: ПОСЛЕДОВАТЕЛЬНОЕ ЧТЕНИЕ =====
    private static long benchmarkRafReadSequential(String path, int count) throws IOException {
        long start = System.nanoTime();
        try (RandomAccessFile raf = new RandomAccessFile(path, "r")) {
            byte[] buf = new byte[RECORD_SIZE];
            for (int i = 0; i < count; i++) {
                raf.readFully(buf);
            }
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== RANDOMACCESSFILE: СЛУЧАЙНОЕ ЧТЕНИЕ =====
    private static long benchmarkRafReadRandom(String path, int[] indices) throws IOException {
        File file = new File(path);
        if (!file.exists() || file.length() < 100_000L * RECORD_SIZE) {
            try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
                raf.setLength(100_000L * RECORD_SIZE);
            }
        }

        long start = System.nanoTime();
        try (RandomAccessFile raf = new RandomAccessFile(path, "r")) {
            byte[] buf = new byte[RECORD_SIZE];
            for (int idx : indices) {
                raf.seek((long) idx * RECORD_SIZE);
                raf.readFully(buf);
            }
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== RANDOMACCESSFILE: ЗАПИСЬ ПО СМЕЩЕНИЮ (демонстрация) =====
    public static void demonstrateRandomAccess() throws IOException {
        File file = new File(RANDOM_ACCESS_FILE);

        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            raf.setLength(100L * RECORD_SIZE);

            // Запись в середину файла
            raf.seek(50L * RECORD_SIZE);
            raf.write(encodeRecord(new String[]{"http://mid.com", "EMAIL", "mid@example.com", "2026-01-01 00:00:00"}));

            // Запись в начало
            raf.seek(0);
            raf.write(encodeRecord(new String[]{"http://first.com", "PHONE", "+79991112233", "2026-01-01 00:00:00"}));

            // Запись в конец
            raf.seek(99L * RECORD_SIZE);
            raf.write(encodeRecord(new String[]{"http://last.com", "EMAIL", "last@example.com", "2026-01-01 00:00:00"}));
        }

        System.out.println("✓ Демонстрация RandomAccessFile: запись по смещению выполнена");
        System.out.println("  Файл: " + RANDOM_ACCESS_FILE);
        System.out.println("  Размер: " + (file.length() / 1024) + " КБ");
    }

    // ===== FILECHANNEL: ЗАПИСЬ =====
    private static long benchmarkFcWrite(List<String[]> data) throws IOException {
        Path path = Paths.get(FC_FILE);

        long start = System.nanoTime();
        try (FileChannel channel = FileChannel.open(path,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.WRITE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer buf = ByteBuffer.allocate(RECORD_SIZE);
            for (String[] record : data) {
                buf.clear();
                buf.put(encodeRecord(record));
                buf.flip();
                channel.write(buf);
            }
            channel.force(true);
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== FILECHANNEL: ПОСЛЕДОВАТЕЛЬНОЕ ЧТЕНИЕ =====
    private static long benchmarkFcReadSequential(String path, int count) throws IOException {
        long start = System.nanoTime();
        try (FileChannel channel = FileChannel.open(Paths.get(path),
                java.nio.file.StandardOpenOption.READ)) {
            ByteBuffer buf = ByteBuffer.allocate(RECORD_SIZE);
            for (int i = 0; i < count; i++) {
                buf.clear();
                channel.read(buf);
            }
        }
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== MAPPEDBYTEBUFFER: ЗАПИСЬ =====
    private static long benchmarkMmapWrite(List<String[]> data) throws IOException {
        Path path = Paths.get(MMAP_FILE);
        long fileSize = (long) data.size() * RECORD_SIZE;

        long start = System.nanoTime();
        MappedByteBuffer mbb = null;
        try (FileChannel channel = FileChannel.open(path,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.READ,
                java.nio.file.StandardOpenOption.WRITE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING)) {
            mbb = channel.map(FileChannel.MapMode.READ_WRITE, 0, fileSize);
            for (String[] record : data) {
                mbb.put(encodeRecord(record));
            }
            mbb.force();
        }
        // Принудительно освобождаем маппинг (критично для Windows!)
        unmap(mbb);
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== MAPPEDBYTEBUFFER: ПОСЛЕДОВАТЕЛЬНОЕ ЧТЕНИЕ =====
    private static long benchmarkMmapReadSequential(String path, int count) throws IOException {
        long start = System.nanoTime();
        MappedByteBuffer mbb = null;
        try (FileChannel channel = FileChannel.open(Paths.get(path),
                java.nio.file.StandardOpenOption.READ)) {
            mbb = channel.map(FileChannel.MapMode.READ_ONLY, 0,
                    (long) count * RECORD_SIZE);
            byte[] buf = new byte[RECORD_SIZE];
            for (int i = 0; i < count; i++) {
                mbb.get(buf);
            }
        }
        unmap(mbb);
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== MAPPEDBYTEBUFFER: СЛУЧАЙНОЕ ЧТЕНИЕ =====
    private static long benchmarkMmapReadRandom(String path, int[] indices) throws IOException {
        File file = new File(path);
        if (!file.exists() || file.length() < 100_000L * RECORD_SIZE) {
            MappedByteBuffer mbb0 = null;
            try (FileChannel channel = FileChannel.open(Paths.get(path),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.READ,
                    java.nio.file.StandardOpenOption.WRITE)) {
                mbb0 = channel.map(FileChannel.MapMode.READ_WRITE, 0,
                        100_000L * RECORD_SIZE);
                byte[] empty = new byte[RECORD_SIZE];
                for (int i = 0; i < 100_000; i++) {
                    mbb0.put(empty);
                }
            }
            unmap(mbb0);
        }

        long start = System.nanoTime();
        MappedByteBuffer mbb = null;
        try (FileChannel channel = FileChannel.open(Paths.get(path),
                java.nio.file.StandardOpenOption.READ)) {
            mbb = channel.map(FileChannel.MapMode.READ_ONLY, 0, file.length());
            byte[] buf = new byte[RECORD_SIZE];
            for (int idx : indices) {
                mbb.position(idx * RECORD_SIZE);
                mbb.get(buf);
            }
        }
        unmap(mbb);
        return (System.nanoTime() - start) / 1_000_000;
    }

    // ===== ЗАМЕР ПАМЯТИ =====
    private static void benchmarkMemory() throws IOException, InterruptedException {
        // Принудительный GC
        System.gc();
        Thread.sleep(100);
        long baseMemory = getUsedMemoryMb();
        System.out.println("Базовое потребление памяти: " + baseMemory + " МБ\n");

        // Замер для MappedByteBuffer (100 000 записей)
        System.out.println("--- MappedByteBuffer (100 000 записей) ---");
        long beforeMmap = getUsedMemoryMb();
        List<String[]> data = generateTestData(100_000);
        benchmarkMmapWrite(data);
        long afterMmap = getUsedMemoryMb();
        System.out.println("  До: " + beforeMmap + " МБ");
        System.out.println("  После: " + afterMmap + " МБ");
        System.out.println("  Прирост: " + (afterMmap - beforeMmap) + " МБ");
        System.out.println("  Размер файла на диске: " +
                (new File(MMAP_FILE).length() / (1024 * 1024)) + " МБ");
        System.out.println();

        // Замер для FileChannel
        System.out.println("--- FileChannel (100 000 записей) ---");
        long beforeFc = getUsedMemoryMb();
        benchmarkFcWrite(data);
        long afterFc = getUsedMemoryMb();
        System.out.println("  До: " + beforeFc + " МБ");
        System.out.println("  После: " + afterFc + " МБ");
        System.out.println("  Прирост: " + (afterFc - beforeFc) + " МБ");
        System.out.println();

        // Замер для RandomAccessFile
        System.out.println("--- RandomAccessFile (100 000 записей) ---");
        long beforeRaf = getUsedMemoryMb();
        benchmarkRafWrite(data);
        long afterRaf = getUsedMemoryMb();
        System.out.println("  До: " + beforeRaf + " МБ");
        System.out.println("  После: " + afterRaf + " МБ");
        System.out.println("  Прирост: " + (afterRaf - beforeRaf) + " МБ");
    }
}