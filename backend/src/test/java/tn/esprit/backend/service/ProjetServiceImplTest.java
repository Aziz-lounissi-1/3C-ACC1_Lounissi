package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.ProjetServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjetServiceImplTest {

    @Mock ProjetRepository projetRepository;

    @InjectMocks
    ProjetServiceImpl service;

    private Projet projet(Long id) {
        Projet p = new Projet();
        p.setId(id);
        p.setSujet("Projet " + id);
        return p;
    }

    @Test
    void add_and_update() {
        Projet p = projet(1L);
        when(projetRepository.save(p)).thenReturn(p);

        assertEquals("Projet 1", service.addProjet(p).getSujet());
        assertEquals(1L, service.updateProjet(p).getId());
    }

    @Test
    void getById_foundAndNotFound() {
        when(projetRepository.findById(1L)).thenReturn(Optional.of(projet(1L)));
        when(projetRepository.findById(2L)).thenReturn(Optional.empty());

        assertNotNull(service.getProjetById(1L));
        assertNull(service.getProjetById(2L));
    }

    @Test
    void getAll_and_delete() {
        when(projetRepository.findAll()).thenReturn(List.of(projet(1L), projet(2L), projet(3L)));

        assertEquals(3, service.getAllProjets().size());
        service.deleteProjet(3L);
        verify(projetRepository).deleteById(3L);
    }
}
