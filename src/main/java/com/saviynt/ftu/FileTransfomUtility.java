package com.saviynt.ftu;

import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.*;
import java.util.Properties;

import org.apache.poi.ss.usermodel.*;
import java.io.File;

public class FileTransfomUtility {

    public static void main(String[] args) {
        Map<String, String> arguments = new HashMap<>();
        arguments.put("configpath", "D:/Thousif Files/Saviynt/ftuconfig.properties");
        TransformFile(arguments);
    }

    public static void TransformFile(Map<String, String> arguments) {
        Properties prop = new Properties();
        try {
            // Load config
            FileInputStream fis = new FileInputStream(arguments.get("configpath"));
            prop.load(fis);

            // Read input/output paths from properties
            String inputFile = prop.getProperty("sftp.inputPath");
            System.out.println(inputFile);
            String outputFile = prop.getProperty("output.localPath");


            TransformData transformer = new TransformData(prop);

            List<Map<String, String>> inputData = readInputFile(inputFile);

            // Step 2: Apply transformations
            List<Map<String, String>> transformed = transformer.applyTransform(inputData);

            // Step 3: Write output CSV
            writeCsv(outputFile, transformed);

            System.out.println("Transformation complete. Output written to " + outputFile);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Detect file type and read accordingly
    public static List<Map<String, String>> readInputFile(String filePath) throws Exception {
        if (filePath.endsWith(".csv")) {
            return readCsv(filePath);
        } else if (filePath.endsWith(".xls") || filePath.endsWith(".xlsx")) {
            return readExcel(filePath);
        } else {
            throw new IllegalArgumentException("Unsupported file format: " + filePath);
        }
    }

    // Read CSV into List<Map<String,String>>
    public static List<Map<String, String>> readCsv(String filePath) throws Exception {
        List<Map<String, String>> rows = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String headerLine = br.readLine();
            if (headerLine == null) return rows;

            String[] headers = headerLine.split(",");
            String line;

            while ((line = br.readLine()) != null) {
                String[] values = line.split(",", -1);
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    row.put(headers[i].trim(), i < values.length ? values[i].trim() : "");
                }
                rows.add(row);
            }
        }
        return rows;
    }

    // Read Excel (xls/xlsx) into List<Map<String,String>>
    public static List<Map<String, String>> readExcel(String filePath) throws Exception {
        List<Map<String, String>> rows = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(new File(filePath))) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();

            if (!rowIterator.hasNext()) return rows;

            // First row is header
            Row headerRow = rowIterator.next();
            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) {
                headers.add(cell.toString().trim());
            }

            // Remaining rows are data
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                Map<String, String> dataRow = new LinkedHashMap<>();
                for (int i = 0; i < headers.size(); i++) {
                    Cell cell = row.getCell(i, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                    dataRow.put(headers.get(i), cell.toString().trim());
                }
                rows.add(dataRow);
            }
        }
        return rows;
    }

    // Write List<Map<String,String>> back to CSV
    public static void writeCsv(String filePath, List<Map<String, String>> data) throws Exception {
        if (data.isEmpty()) return;

        try (FileWriter writer = new FileWriter(filePath)) {
            // Write headers
            Set<String> headers = data.get(0).keySet();
            writer.write(String.join(",", headers) + "\n");

            // Write rows
            for (Map<String, String> row : data) {
                List<String> values = new ArrayList<>();
                for (String h : headers) {
                    values.add(row.getOrDefault(h, ""));
                }
                writer.write(String.join(",", values) + "\n");
            }
        }
    }
}
