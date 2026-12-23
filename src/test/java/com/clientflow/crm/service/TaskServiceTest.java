package com.clientflow.crm.service;

import com.clientflow.crm.entity.Task;
import com.clientflow.crm.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void findAllReturnsTasksOrderedByDueDateAsc() {
        Task task = new Task();
        task.setTitle("Call client");
        when(taskRepository.findAllByOrderByDueDateAsc()).thenReturn(List.of(task));

        assertThat(taskService.findAll()).containsExactly(task);
    }

    @Test
    void getByIdReturnsTaskWhenFound() {
        Task task = new Task();
        when(taskRepository.findById(2L)).thenReturn(Optional.of(task));

        assertThat(taskService.getById(2L)).isSameAs(task);
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(taskRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getById(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Task not found: 99");
    }

    @Test
    void saveAndDeleteDelegateToRepository() {
        Task task = new Task();
        when(taskRepository.save(task)).thenReturn(task);

        assertThat(taskService.save(task)).isSameAs(task);
        taskService.delete(2L);
        verify(taskRepository).deleteById(2L);
    }
}
