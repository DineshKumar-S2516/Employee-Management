package com.example.Crud_Operations.Controller;

import com.example.Crud_Operations.Entity.Employee;
import com.example.Crud_Operations.Export.EmployeeExcelExporter;
import com.example.Crud_Operations.Export.EmployeePdfExporter;
import com.example.Crud_Operations.Service.EmployeeService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class EmployeeController {

    @Autowired
    private EmployeeService service;

    @GetMapping("/")
    public String viewHomePage(Model model, HttpServletResponse response) {

        // 🚫 prevent back button after logout
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        model.addAttribute("employees", service.getAllEmployees());
        model.addAttribute("isAdmin", isAdmin());

        return "index";
    }

    @GetMapping("/export/pdf")
    public void exportToPDF(
            HttpServletResponse response)
            throws Exception {

        response.setContentType(
                "application/pdf"
        );

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=employees.pdf"
        );

        List<Employee> listEmployees =
                service.getAllEmployees();

        EmployeePdfExporter exporter =
                new EmployeePdfExporter(
                        listEmployees
                );

        exporter.export(response);
    }

    @GetMapping("/export/excel")
    public void exportToExcel(
            HttpServletResponse response)
            throws Exception {

        response.setContentType(
                "application/octet-stream"
        );

        response.setHeader(
                "Content-Disposition",
                "attachment; filename=employees.xlsx"
        );

        List<Employee> listEmployees =
                service.getAllEmployees();

        EmployeeExcelExporter exporter =
                new EmployeeExcelExporter(
                        listEmployees
                );

        exporter.export(response);
    }

    @GetMapping("/showNewEmployeeForm")
    public String showNewEmployeeForm(
            Model model) {

        Employee employee =
                new Employee();

        model.addAttribute(
                "employee",
                employee
        );

        return "add-employee";
    }

    @PostMapping("/saveEmployee")
    public String saveEmployee(
            @ModelAttribute("employee")
            Employee employee) {

        service.saveEmployee(employee);

        return "redirect:/";
    }

    @PostMapping("/importEmployees")
    public String importEmployees(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {

        try {
            int importedCount = service.importEmployees(file);

            redirectAttributes.addFlashAttribute(
                    "message",
                    importedCount + " employee record(s) imported successfully."
            );
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Could not import the file. Please upload a valid Excel or CSV file."
            );
        }

        return "redirect:/";
    }

    @GetMapping("/showFormForUpdate/{id}")
    public String showFormForUpdate(
            @PathVariable Long id,
            Model model) {

        Employee employee =
                service.getEmployeeById(id);

        model.addAttribute(
                "employee",
                employee
        );

        return "edit-employee";
    }

    @GetMapping("/deleteEmployee/{id}")
    public String deleteEmployee(
            @PathVariable Long id) {

        service.deleteEmployee(id);

        return "redirect:/";
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
