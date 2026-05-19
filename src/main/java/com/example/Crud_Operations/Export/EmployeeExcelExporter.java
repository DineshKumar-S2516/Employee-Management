package com.example.Crud_Operations.Export;

import com.example.Crud_Operations.Entity.Employee;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.List;

public class EmployeeExcelExporter {

    private XSSFWorkbook workbook;
    private Sheet sheet;
    private List<Employee> listEmployees;

    public EmployeeExcelExporter(List<Employee> listEmployees) {
        this.listEmployees = listEmployees;
        workbook = new XSSFWorkbook();
    }

    private void writeHeader() {

        sheet = workbook.createSheet("Employees");

        Row row = sheet.createRow(0);

        row.createCell(0).setCellValue("ID");
        row.createCell(1).setCellValue("Name");
        row.createCell(2).setCellValue("Email");
        row.createCell(3).setCellValue("Department");
    }

    private void writeData() {

        int rowCount = 1;

        for (Employee employee : listEmployees) {

            Row row = sheet.createRow(rowCount++);

            row.createCell(0).setCellValue(employee.getId());
            row.createCell(1).setCellValue(employee.getName());
            row.createCell(2).setCellValue(employee.getEmail());
            row.createCell(3).setCellValue(employee.getDepartment());
        }
    }

    public void export(HttpServletResponse response) throws Exception {

        writeHeader();
        writeData();

        ServletOutputStream outputStream = response.getOutputStream();

        workbook.write(outputStream);

        workbook.close();
        outputStream.close();
    }
}