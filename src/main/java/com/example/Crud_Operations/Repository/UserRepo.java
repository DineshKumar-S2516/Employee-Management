package com.example.Crud_Operations.Repository;

import com.example.Crud_Operations.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepo extends JpaRepository<User, Long> {

    List<User> findAllByUsernameIgnoreCaseOrderByIdDesc(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findFirstByEmailIgnoreCaseOrderByIdDesc(String email);

    Optional<User> findByResetToken(String resetToken);
}
