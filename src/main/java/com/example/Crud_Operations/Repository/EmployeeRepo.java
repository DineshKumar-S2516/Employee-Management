package com.example.Crud_Operations.Repository;

import com.example.Crud_Operations.Entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepo extends JpaRepository<Employee,Long> {
}
