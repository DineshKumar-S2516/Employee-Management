package com.example.Crud_Operations.Export;

import com.example.Crud_Operations.Entity.Employee;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

public class EmployeePdfExporter {

    private List<Employee> listEmployees;

    public EmployeePdfExporter(List<Employee> listEmployees) {
        this.listEmployees = listEmployees;
    }

    public void export(HttpServletResponse response) throws Exception {

        Document document = new Document();

        PdfWriter.getInstance(document, response.getOutputStream());

        document.open();

        Paragraph p = new Paragraph("Employee List");
        document.add(p);

        PdfPTable table = new PdfPTable(4);

        table.addCell("ID");
        table.addCell("Name");
        table.addCell("Email");
        table.addCell("Department");

        for (Employee employee : listEmployees) {

            table.addCell(String.valueOf(employee.getId()));
            table.addCell(employee.getName());
            table.addCell(employee.getEmail());
            table.addCell(employee.getDepartment());
        }

        document.add(table);

        document.close();
    }
}