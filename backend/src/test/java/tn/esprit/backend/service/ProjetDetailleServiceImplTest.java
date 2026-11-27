package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.ProjetDetailleServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjetDetailleServiceImplTest {

    @Mock ProjetDetailleRepository projetDetailleRepository;
    @Mock ProjetRepository projetRepository;

    @InjectMocks
    ProjetDetailleServiceImpl service;

    private ProjetDetaille pd(Long id) {
        ProjetDetaille p = new ProjetDetaille();
        p.setId(id);
        p.setDescription("Pipeline CI/CD");
        p.setTechnologie("Spring Boot");
        p.setCoutProvisoire(1500.0);
        p.setDateDebut(LocalDate.of(2026, 11, 1));
        return p;
    }

    @Test
    void add_update_get_delete() {
        ProjetDetaille p = pd(1L);
        when(projetDetailleRepository.save(p)).thenReturn(p);
        when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(p));

        assertEquals("Spring Boot", service.addProjetDetaille(p).getTechnologie());
        assertEquals(1500.0, service.updateProjetDetaille(p).getCoutProvisoire());
        assertNotNull(service.getProjetDetailleById(1L));
        service.deleteProjetDetaille(1L);
        verify(projetDetailleRepository).deleteById(1L);
    }

    @Test
    void getAll_and_byProjet() {
        when(projetDetailleRepository.findAll()).thenReturn(List.of(pd(1L), pd(2L)));
        when(projetDetailleRepository.findByProjetId(5L)).thenReturn(List.of(pd(1L)));

        assertEquals(2, service.getAllProjetsDetailles().size());
        assertEquals(1, service.getProjetDetaillesByProjet(5L).size());
    }

    @Test
    void assignToProjet_setsProjet() {
        Projet projet = new Projet();
        projet.setId(5L);
        when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(pd(1L)));
        when(projetRepository.findById(5L)).thenReturn(Optional.of(projet));
        when(projetDetailleRepository.save(any(ProjetDetaille.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(5L, service.assignProjetDetailleToProjet(1L, 5L).getProjet().getId());
    }

    @Test
    void assignToProjet_unknownProjetDetaille_throwsNotFound() {
        when(projetDetailleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.assignProjetDetailleToProjet(99L, 5L));
        verify(projetDetailleRepository, never()).save(any());
    }

    @Test
    void assignToProjet_unknownProjet_throwsNotFound() {
        when(projetDetailleRepository.findById(1L)).thenReturn(Optional.of(pd(1L)));
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.assignProjetDetailleToProjet(1L, 99L));
    }
}
