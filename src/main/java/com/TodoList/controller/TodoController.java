package com.TodoList.controller;

import com.TodoList.dto.TodoCreateDto;
import com.TodoList.dto.TodoResponseDto;
import com.TodoList.dto.TodoUpdateDto;
import com.TodoList.service.TodoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/todos")
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    @PostMapping
    public ResponseEntity<TodoResponseDto> createTodo(@Valid @RequestBody TodoCreateDto dto) {
        TodoResponseDto created = todoService.createTodo(dto);
        return ResponseEntity.status(201).body(created);
    }

    /**
     * List todos with pagination and optional filters:
     * GET /api/todos?page=0&size=20&sort=dueDate,asc&completed=true&title=shop
     */
    @GetMapping
    public ResponseEntity<Page<TodoResponseDto>> listTodos(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Boolean completed,
            @RequestParam(name = "title", required = false) String titleContains
    ) {
        Page<TodoResponseDto> todos = todoService.getTodos(page, size, sort, completed, titleContains);
        return ResponseEntity.ok(todos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TodoResponseDto> getTodo(@PathVariable UUID id) {
        return ResponseEntity.ok(todoService.getTodoById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TodoResponseDto> updateTodo(@PathVariable UUID id,
                                                      @Valid @RequestBody TodoUpdateDto dto) {
        return ResponseEntity.ok(todoService.updateTodo(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTodo(@PathVariable UUID id) {
        todoService.deleteTodo(id);
        return ResponseEntity.noContent().build();
    }
}
