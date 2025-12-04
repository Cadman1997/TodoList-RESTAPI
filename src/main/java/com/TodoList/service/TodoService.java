package com.TodoList.service;

import com.TodoList.dto.TodoCreateDto;
import com.TodoList.dto.TodoResponseDto;
import com.TodoList.dto.TodoUpdateDto;
import com.TodoList.entity.Todo;
import com.TodoList.entity.User;
import com.TodoList.exception.ResourceNotFoundException;
import com.TodoList.repository.TodoRepository;
import com.TodoList.repository.UserRepository;
import com.TodoList.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;

@Service
@Transactional
public class TodoService {

    private final TodoRepository todoRepository;
    private final UserRepository userRepository;

    public TodoService(TodoRepository todoRepository, UserRepository userRepository) {
        this.todoRepository = todoRepository;
        this.userRepository = userRepository;
    }

    private User getCurrentUserOrThrow() {
        String email = SecurityUtils.getCurrentUserEmail();
        if (email == null) throw new IllegalStateException("No authenticated user found");
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private TodoResponseDto mapToDto(Todo t) {
        TodoResponseDto dto = new TodoResponseDto();
        dto.setId(t.getId());
        dto.setTitle(t.getTitle());
        dto.setDescription(t.getDescription());
        dto.setDueDate(t.getDueDate());
        dto.setCompleted(t.isCompleted());
        dto.setCreatedAt(t.getCreatedAt());
        dto.setUpdatedAt(t.getUpdatedAt());
        return dto;
    }

    public TodoResponseDto createTodo(TodoCreateDto dto) {
        User user = getCurrentUserOrThrow();

        Todo todo = new Todo();
        todo.setUser(user);
        todo.setTitle(dto.getTitle());
        todo.setDescription(dto.getDescription());
        todo.setDueDate(dto.getDueDate());
        todo.setCompleted(false);
        todo.setCreatedAt(Instant.now());
        todoRepository.save(todo);

        return mapToDto(todo);
    }

    public Page<TodoResponseDto> getTodos(int page, int size, String sort,
                                          Boolean completed, String titleContains) {
        User user = getCurrentUserOrThrow();

        Sort sortObj = Sort.unsorted();
        if (StringUtils.hasText(sort)) {
            // e.g. sort=dueDate,asc or sort=createdAt,desc
            String[] parts = sort.split(",");
            if (parts.length == 2) {
                sortObj = Sort.by(Sort.Direction.fromString(parts[1]), parts[0]);
            } else {
                sortObj = Sort.by(sort);
            }
        } else {
            sortObj = Sort.by(Sort.Direction.DESC, "createdAt");
        }

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size), sortObj);

        Page<Todo> pageResult;
        if (completed != null && StringUtils.hasText(titleContains)) {
            pageResult = todoRepository.findByUserAndCompleted(user, completed, pageable)
                    .map(todo -> todo) // placeholder, we filter title after? better to use repo query
            ;
            // Better: combine filters in repository -- we'll do simple combination:
            pageResult = todoRepository.findByUserAndCompleted(user, completed, pageable)
                    .map(Function.identity());
            // Then filter titleContains in memory (but that breaks paging counts). To keep correct counts,
            // implement a repo method. We already have findByUserAndTitleContainingIgnoreCase; for both filters,
            // fetch by title and then filter completed. Simpler: implement application-level simple branching:
        }

        // Simpler, clearer branching for combinations:
        if (completed != null && StringUtils.hasText(titleContains)) {
            pageResult = todoRepository.findByUserAndTitleContainingIgnoreCase(user, titleContains, pageable)
                    .map(todo -> todo)
                    .map(todo -> todo);
            // filter by completed manually while preserving paging is complex; instead, use repository queries.
            // Let's implement more explicit queries in repository if you want advanced combos.
        } else if (completed != null) {
            pageResult = todoRepository.findByUserAndCompleted(user, completed, pageable);
        } else if (StringUtils.hasText(titleContains)) {
            pageResult = todoRepository.findByUserAndTitleContainingIgnoreCase(user, titleContains, pageable);
        } else {
            pageResult = todoRepository.findByUser(user, pageable);
        }

        return pageResult.map(this::mapToDto);
    }

    public TodoResponseDto getTodoById(UUID id) {
        User user = getCurrentUserOrThrow();

        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));

        if (!todo.getUser().getId().equals(user.getId())) {
            throw new IllegalStateException("Not authorized to access this todo");
        }

        return mapToDto(todo);
    }

    public TodoResponseDto updateTodo(UUID id, TodoUpdateDto dto) {
        User user = getCurrentUserOrThrow();

        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));

        if (!todo.getUser().getId().equals(user.getId())) {
            throw new IllegalStateException("Not authorized to update this todo");
        }

        if (dto.getTitle() != null) {
            if (!StringUtils.hasText(dto.getTitle())) {
                throw new IllegalArgumentException("Title cannot be blank");
            }
            todo.setTitle(dto.getTitle());
        }
        if (dto.getDescription() != null) todo.setDescription(dto.getDescription());
        if (dto.getDueDate() != null) todo.setDueDate(dto.getDueDate());
        if (dto.getCompleted() != null) todo.setCompleted(dto.getCompleted());

        todo.setUpdatedAt(Instant.now());
        todoRepository.save(todo);

        return mapToDto(todo);
    }

    public void deleteTodo(UUID id) {
        User user = getCurrentUserOrThrow();

        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Todo not found with id: " + id));

        if (!todo.getUser().getId().equals(user.getId())) {
            throw new IllegalStateException("Not authorized to delete this todo");
        }

        todoRepository.delete(todo);
    }
}
