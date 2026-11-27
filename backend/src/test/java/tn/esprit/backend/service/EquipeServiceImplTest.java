package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EquipeServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EquipeServiceImplTest {

    @Mock EquipeRepository equipeRepository;
    @Mock EntrepriseRepository entrepriseRepository;
    @Mock ProjetRepository projetRepository;

    @InjectMocks
    EquipeServiceImpl equipeService;

    private Equipe equipe(Long id) {
        Equipe e = new Equipe();
        e.setId(id);
        e.setNom("Equipe " + id);
        e.setSpecialite("DevOps");
        return e;
    }

    @Test
    void addEquipe_saves() {
        Equipe e = equipe(1L);
        when(equipeRepository.save(e)).thenReturn(e);

        assertEquals("Equipe 1", equipeService.addEquipe(e).getNom());
    }

    @Test
    void getAllEquipes_returnsList() {
        when(equipeRepository.findAll()).thenReturn(List.of(equipe(1L), equipe(2L)));

        assertEquals(2, equipeService.getAllEquipes().size());
    }

    @Test
    void getEquipesByEntreprise_delegatesToRepository() {
        when(equipeRepository.findByEntrepriseId(3L)).thenReturn(List.of(equipe(1L)));

        assertEquals(1, equipeService.getEquipesByEntreprise(3L).size());
    }

    @Test
    void assignEquipeToEntreprise_setsEntreprise() {
        Equipe e = equipe(1L);
        Entreprise ent = new Entreprise();
        ent.setId(7L);
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(e));
        when(entrepriseRepository.findById(7L)).thenReturn(Optional.of(ent));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe result = equipeService.assignEquipeToEntreprise(1L, 7L);

        assertEquals(7L, result.getEntreprise().getId());
    }

    @Test
    void assignEquipeToProjet_addsProjet() {
        Equipe e = equipe(1L);
        Projet p = new Projet();
        p.setId(4L);
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(e));
        when(projetRepository.findById(4L)).thenReturn(Optional.of(p));
        when(equipeRepository.save(any(Equipe.class))).thenAnswer(inv -> inv.getArgument(0));

        Equipe result = equipeService.assignEquipeToProjet(1L, 4L);

        assertTrue(result.getProjets().contains(p));
    }

    @Test
    void assignEquipeToEntreprise_unknownEquipe_throwsNotFound() {
        when(equipeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> equipeService.assignEquipeToEntreprise(99L, 1L));
        verify(equipeRepository, never()).save(any());
    }

    @Test
    void assignEquipeToEntreprise_unknownEntreprise_throwsNotFound() {
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe(1L)));
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> equipeService.assignEquipeToEntreprise(1L, 99L));
    }

    @Test
    void assignEquipeToProjet_unknownProjet_throwsNotFound() {
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe(1L)));
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> equipeService.assignEquipeToProjet(1L, 99L));
    }

    @Test
    void updateEquipe_and_getById() {
        Equipe e = equipe(3L);
        when(equipeRepository.save(e)).thenReturn(e);
        when(equipeRepository.findById(3L)).thenReturn(Optional.of(e));

        assertEquals(3L, equipeService.updateEquipe(e).getId());
        assertNotNull(equipeService.getEquipeById(3L));
    }

    @Test
    void deleteEquipe_delegatesToRepository() {
        equipeService.deleteEquipe(2L);

        verify(equipeRepository).deleteById(2L);
    }
}
