package com.TodoList.repository;

import com.TodoList.entity.Todo;
import com.TodoList.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TodoRepository extends JpaRepository<Todo, UUID> {

    Page<Todo> findByUser(User user, Pageable pageable);

    Page<Todo> findByUserAndCompleted(User user, boolean completed, Pageable pageable);

    Page<Todo> findByUserAndTitleContainingIgnoreCase(User user, String title, Pageable pageable);

}
