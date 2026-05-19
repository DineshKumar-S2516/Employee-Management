package com.example.Crud_Operations.Service;

import com.example.Crud_Operations.Entity.Employee;
import com.example.Crud_Operations.Repository.EmployeeRepo;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.ImageRenderInfo;
import com.itextpdf.text.pdf.parser.PdfReaderContentParser;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import com.itextpdf.text.pdf.parser.RenderListener;
import com.itextpdf.text.pdf.parser.TextRenderInfo;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class EmployeeService {

    @Autowired
    private EmployeeRepo repository;

    // Get All Employees
    public List<Employee> getAllEmployees() {
        return repository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    // Save Employee
    public void saveEmployee(Employee employee) {
        repository.save(employee);
    }

    public int importEmployees(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a file to import.");
        }

        String fileName = file.getOriginalFilename() == null
                ? ""
                : file.getOriginalFilename().toLowerCase(Locale.ROOT);

        List<Employee> employees;

        if (fileName.endsWith(".xlsx") || fileName.endsWith(".xls")) {
            employees = readExcelEmployees(file);
        } else if (fileName.endsWith(".csv")) {
            employees = readCsvEmployees(file);
        } else if (fileName.endsWith(".pdf")) {
            employees = readPdfEmployees(file);
        } else {
            throw new IllegalArgumentException("Invalid file type. Upload .xlsx, .xls, .csv, or .pdf only.");
        }

        if (employees.isEmpty()) {
            throw new IllegalArgumentException("No employee data found. Add at least one data row.");
        }

        repository.saveAll(employees);
        return employees.size();
    }

    // Get Employee By ID
    public Employee getEmployeeById(Long id) {
        return repository.findById(id).orElse(null);
    }

    // Delete Employee
    public void deleteEmployee(Long id) {
        repository.deleteById(id);
    }

    private List<Employee> readExcelEmployees(MultipartFile file) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                throw new IllegalArgumentException("Excel sheet is empty.");
            }

            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {
                throw new IllegalArgumentException("Invalid file structure. First row must be: ID, Name, Email, Department.");
            }

            int dataStartColumn = getDataStartColumn(
                    formatter.formatCellValue(headerRow.getCell(0)),
                    formatter.formatCellValue(headerRow.getCell(1)),
                    formatter.formatCellValue(headerRow.getCell(2)),
                    formatter.formatCellValue(headerRow.getCell(3))
            );

            List<Employee> employees = new ArrayList<>();

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);

                if (row == null || isBlankRow(row, formatter)) {
                    continue;
                }

                validateImportedId(rowIndex + 1, getCellValue(row.getCell(0), formatter), dataStartColumn);

                String name = getCellValue(row.getCell(dataStartColumn), formatter);
                String email = getCellValue(row.getCell(dataStartColumn + 1), formatter);
                String department = getCellValue(row.getCell(dataStartColumn + 2), formatter);

                validateEmployeeRow(rowIndex + 1, name, email, department);
                employees.add(new Employee(name, email, department));
            }

            return employees;
        }
    }

    private List<Employee> readCsvEmployees(MultipartFile file) throws IOException {
        List<Employee> employees = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String header = reader.readLine();

            if (header == null) {
                throw new IllegalArgumentException("CSV file is empty.");
            }

            List<String> headerColumns = parseCsvLine(header);

            if (headerColumns.size() < 3) {
                throw new IllegalArgumentException("CSV header must be: ID, Name, Email, Department.");
            }

            String fourthHeader = headerColumns.size() > 3 ? headerColumns.get(3) : "";
            int dataStartColumn = getDataStartColumn(
                    headerColumns.get(0),
                    headerColumns.get(1),
                    headerColumns.get(2),
                    fourthHeader
            );

            String line;
            int rowNumber = 1;

            while ((line = reader.readLine()) != null) {
                rowNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                List<String> columns = parseCsvLine(line);

                if (columns.size() < dataStartColumn + 3) {
                    throw new IllegalArgumentException("Row " + rowNumber
                            + " must contain ID, Name, Email, and Department.");
                }

                validateImportedId(rowNumber, columns.get(0).trim(), dataStartColumn);

                String name = columns.get(dataStartColumn).trim();
                String email = columns.get(dataStartColumn + 1).trim();
                String department = columns.get(dataStartColumn + 2).trim();

                validateEmployeeRow(rowNumber, name, email, department);
                employees.add(new Employee(name, email, department));
            }
        }

        return employees;
    }

    private List<Employee> readPdfEmployees(MultipartFile file) throws IOException {
        PdfReader reader = null;

        try {
            reader = new PdfReader(file.getBytes());
            List<PdfTextItem> textItems = new ArrayList<>();
            PdfReaderContentParser parser = new PdfReaderContentParser(reader);

            for (int pageNumber = 1; pageNumber <= reader.getNumberOfPages(); pageNumber++) {
                int currentPage = pageNumber;

                parser.processContent(pageNumber, new RenderListener() {
                    @Override
                    public void beginTextBlock() {
                    }

                    @Override
                    public void renderText(TextRenderInfo renderInfo) {
                        String text = renderInfo.getText();

                        if (text == null || text.isBlank()) {
                            return;
                        }

                        var startPoint = renderInfo.getBaseline().getStartPoint();

                        textItems.add(new PdfTextItem(
                                currentPage,
                                text.trim(),
                                startPoint.get(0),
                                startPoint.get(1)
                        ));
                    }

                    @Override
                    public void endTextBlock() {
                    }

                    @Override
                    public void renderImage(ImageRenderInfo renderInfo) {
                    }
                });
            }

            try {
                return readEmployeesFromPdfItems(textItems);
            } catch (IllegalArgumentException e) {
                return readEmployeesFromPdfText(extractPdfText(reader));
            }
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    private String extractPdfText(PdfReader reader) throws IOException {
        StringBuilder text = new StringBuilder();

        for (int pageNumber = 1; pageNumber <= reader.getNumberOfPages(); pageNumber++) {
            text.append(PdfTextExtractor.getTextFromPage(reader, pageNumber)).append("\n");
        }

        return text.toString();
    }

    private List<Employee> readEmployeesFromPdfItems(List<PdfTextItem> textItems) {
        List<PdfVisualLine> lines = buildPdfVisualLines(textItems);
        int headerLineIndex = getPdfHeaderLineIndex(lines);
        List<Float> columnStarts = getPdfColumnStarts(lines.get(headerLineIndex));
        List<Employee> employees = new ArrayList<>();
        String[] currentRow = null;
        int rowNumber = 2;

        for (int index = headerLineIndex + 1; index < lines.size(); index++) {
            String[] cells = getPdfLineCells(lines.get(index), columnStarts);
            boolean startsNewRow = cells[0].trim().matches("\\d+");

            if (startsNewRow) {
                if (currentRow != null) {
                    addPdfEmployee(employees, currentRow, rowNumber);
                    rowNumber++;
                }

                currentRow = new String[]{"", "", "", ""};
            } else if (currentRow == null) {
                continue;
            }

            for (int column = 0; column < cells.length; column++) {
                currentRow[column] = appendCellValue(currentRow[column], cells[column]);
            }
        }

        if (currentRow != null) {
            addPdfEmployee(employees, currentRow, rowNumber);
        }

        if (employees.isEmpty()) {
            throw new IllegalArgumentException("No employee data found in PDF.");
        }

        return employees;
    }

    private List<PdfVisualLine> buildPdfVisualLines(List<PdfTextItem> textItems) {
        List<PdfTextItem> sortedItems = new ArrayList<>(textItems);

        sortedItems.sort((first, second) -> {
            int pageCompare = Integer.compare(first.page(), second.page());

            if (pageCompare != 0) {
                return pageCompare;
            }

            int yCompare = Float.compare(second.y(), first.y());

            if (yCompare != 0) {
                return yCompare;
            }

            return Float.compare(first.x(), second.x());
        });

        List<PdfVisualLine> lines = new ArrayList<>();

        for (PdfTextItem item : sortedItems) {
            PdfVisualLine currentLine = lines.isEmpty() ? null : lines.get(lines.size() - 1);

            if (currentLine == null
                    || currentLine.page() != item.page()
                    || Math.abs(currentLine.y() - item.y()) > 3.0f) {
                currentLine = new PdfVisualLine(item.page(), item.y());
                lines.add(currentLine);
            }

            currentLine.add(item);
        }

        return lines;
    }

    private int getPdfHeaderLineIndex(List<PdfVisualLine> lines) {
        for (int index = 0; index < lines.size(); index++) {
            if ("idnameemaildepartment".equals(normalizeHeader(lines.get(index).text()))) {
                return index;
            }
        }

        throw new IllegalArgumentException(
                "Invalid PDF structure. PDF must contain columns: ID, Name, Email, Department."
        );
    }

    private List<Float> getPdfColumnStarts(PdfVisualLine headerLine) {
        List<Float> columnStarts = new ArrayList<>();

        for (PdfTextItem item : headerLine.sortedItems()) {
            String header = normalizeHeader(item.text());

            if ("id".equals(header)
                    || "name".equals(header)
                    || "email".equals(header)
                    || "department".equals(header)) {
                columnStarts.add(item.x());
            }
        }

        if (columnStarts.size() != 4) {
            throw new IllegalArgumentException(
                    "Invalid PDF structure. PDF must contain separate ID, Name, Email, and Department columns."
            );
        }

        return columnStarts.stream().sorted().toList();
    }

    private String[] getPdfLineCells(PdfVisualLine line, List<Float> columnStarts) {
        String[] cells = new String[]{"", "", "", ""};

        for (PdfTextItem item : line.sortedItems()) {
            int column = getPdfColumn(item.x(), columnStarts);
            cells[column] = appendCellValue(cells[column], item.text());
        }

        return cells;
    }

    private int getPdfColumn(float x, List<Float> columnStarts) {
        for (int column = 0; column < columnStarts.size() - 1; column++) {
            float boundary = (columnStarts.get(column) + columnStarts.get(column + 1)) / 2;

            if (x < boundary) {
                return column;
            }
        }

        return columnStarts.size() - 1;
    }

    private void addPdfEmployee(List<Employee> employees, String[] row, int rowNumber) {
        String id = row[0].trim();
        String name = row[1].trim();
        String email = row[2].replaceAll("\\s+", "");
        String department = row[3].trim();

        validateImportedId(rowNumber, id, 1);
        validateEmployeeRow(rowNumber, name, email, department);
        employees.add(new Employee(name, email, department));
    }

    private String appendCellValue(String existingValue, String newValue) {
        if (newValue == null || newValue.isBlank()) {
            return existingValue;
        }

        if (existingValue == null || existingValue.isBlank()) {
            return newValue.trim();
        }

        return existingValue.trim() + " " + newValue.trim();
    }

    private record PdfTextItem(int page, String text, float x, float y) {
    }

    private static class PdfVisualLine {
        private final int page;
        private final float y;
        private final List<PdfTextItem> items = new ArrayList<>();

        private PdfVisualLine(int page, float y) {
            this.page = page;
            this.y = y;
        }

        private int page() {
            return page;
        }

        private float y() {
            return y;
        }

        private void add(PdfTextItem item) {
            items.add(item);
        }

        private List<PdfTextItem> sortedItems() {
            return items.stream()
                    .sorted(Comparator.comparingDouble(PdfTextItem::x))
                    .toList();
        }

        private String text() {
            return sortedItems().stream()
                    .map(PdfTextItem::text)
                    .reduce("", PdfVisualLine::appendText);
        }

        private static String appendText(String left, String right) {
            if (left.isBlank()) {
                return right;
            }

            return left + " " + right;
        }
    }

    private List<Employee> readEmployeesFromPdfText(String pdfText) {
        List<String> lines = Arrays.stream(pdfText.split("\\R"))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();

        int dataStartIndex = getPdfDataStartIndex(lines);

        if ((lines.size() - dataStartIndex) % 4 != 0) {
            throw new IllegalArgumentException(
                    "Invalid PDF table data. Rows must contain ID, Name, Email, and Department."
            );
        }

        List<Employee> employees = new ArrayList<>();
        int rowNumber = 2;

        for (int index = dataStartIndex; index < lines.size(); index += 4) {
            String id = lines.get(index);
            String name = lines.get(index + 1);
            String email = lines.get(index + 2);
            String department = lines.get(index + 3);

            validateImportedId(rowNumber, id, 1);
            validateEmployeeRow(rowNumber, name, email, department);
            employees.add(new Employee(name, email, department));
            rowNumber++;
        }

        return employees;
    }

    private int getDataStartColumn(String first, String second, String third, String fourth) {
        boolean hasIdColumn = "id".equals(normalizeHeader(first));

        if (hasIdColumn
                && isNameHeader(second)
                && "email".equals(normalizeHeader(third))
                && "department".equals(normalizeHeader(fourth))) {
            return 1;
        }

        if (isNameHeader(first)
                && "email".equals(normalizeHeader(second))
                && "department".equals(normalizeHeader(third))) {
            return 0;
        }

        throw new IllegalArgumentException(
                "Invalid file structure. First row must be: ID, Name, Email, Department."
        );
    }

    private int getPdfDataStartIndex(List<String> lines) {
        for (int index = 0; index + 3 < lines.size(); index++) {
            if ("id".equals(normalizeHeader(lines.get(index)))
                    && isNameHeader(lines.get(index + 1))
                    && "email".equals(normalizeHeader(lines.get(index + 2)))
                    && "department".equals(normalizeHeader(lines.get(index + 3)))) {
                return index + 4;
            }
        }

        throw new IllegalArgumentException(
                "Invalid PDF structure. PDF must contain columns: ID, Name, Email, Department."
        );
    }

    private void validateEmployeeRow(int rowNumber, String name, String email, String department) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("Row " + rowNumber + ": employee name is required.");
        }

        if (email.isBlank()) {
            throw new IllegalArgumentException("Row " + rowNumber + ": email is required.");
        }

        if (!email.contains("@")) {
            throw new IllegalArgumentException("Row " + rowNumber + ": email format is invalid.");
        }

        if (department.isBlank()) {
            throw new IllegalArgumentException("Row " + rowNumber + ": department is required.");
        }
    }

    private boolean isNameHeader(String value) {
        String header = normalizeHeader(value);
        return "name".equals(header) || "employeename".equals(header);
    }

    private void validateImportedId(int rowNumber, String id, int dataStartColumn) {
        if (dataStartColumn == 0 || id.isBlank()) {
            return;
        }

        try {
            Long.parseLong(id);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Row " + rowNumber + ": ID must be a number.");
        }
    }

    private String normalizeHeader(String value) {
        return value == null
                ? ""
                : value.replace(" ", "").trim().toLowerCase(Locale.ROOT);
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {
        return getCellValue(row.getCell(0), formatter).isBlank()
                && getCellValue(row.getCell(1), formatter).isBlank()
                && getCellValue(row.getCell(2), formatter).isBlank()
                && getCellValue(row.getCell(3), formatter).isBlank();
    }

    private String getCellValue(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder currentValue = new StringBuilder();
        boolean insideQuotes = false;

        for (int index = 0; index < line.length(); index++) {
            char currentChar = line.charAt(index);

            if (currentChar == '"') {
                insideQuotes = !insideQuotes;
            } else if (currentChar == ',' && !insideQuotes) {
                values.add(currentValue.toString());
                currentValue.setLength(0);
            } else {
                currentValue.append(currentChar);
            }
        }

        values.add(currentValue.toString());
        return values;
    }
}
