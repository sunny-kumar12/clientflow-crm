package com.clientflow.crm.service;

import com.clientflow.crm.entity.Interaction;
import com.clientflow.crm.repository.InteractionRepository;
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
class InteractionServiceTest {

    @Mock
    private InteractionRepository interactionRepository;

    @InjectMocks
    private InteractionService interactionService;

    @Test
    void findAllReturnsInteractionsOrderedByDateDesc() {
        Interaction i = new Interaction();
        i.setSubject("Kickoff Call");
        when(interactionRepository.findAllByOrderByInteractionDateDesc())
                .thenReturn(List.of(i));

        assertThat(interactionService.findAll()).containsExactly(i);
    }

    @Test
    void getByIdReturnsInteractionWhenFound() {
        Interaction i = new Interaction();
        when(interactionRepository.findById(10L)).thenReturn(Optional.of(i));

        assertThat(interactionService.getById(10L)).isSameAs(i);
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(interactionRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> interactionService.getById(404L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Interaction not found: 404");
    }

    @Test
    void saveAndDeleteDelegateToRepository() {
        Interaction i = new Interaction();
        when(interactionRepository.save(i)).thenReturn(i);

        assertThat(interactionService.save(i)).isSameAs(i);
        interactionService.delete(10L);
        verify(interactionRepository).deleteById(10L);
    }
}
