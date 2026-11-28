package com.awd.policy.service;

import com.awd.policy.dto.FormuleRequest;
import com.awd.policy.dto.FormuleResponse;
import com.awd.policy.entity.Formule;
import com.awd.policy.exception.ConflictException;
import com.awd.policy.exception.ResourceNotFoundException;
import com.awd.policy.mapper.PolicyMapper;
import com.awd.policy.repository.ContratRepository;
import com.awd.policy.repository.FormuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class FormuleService {

    private final FormuleRepository formuleRepository;
    private final ContratRepository contratRepository;

    public FormuleService(FormuleRepository formuleRepository, ContratRepository contratRepository) {
        this.formuleRepository = formuleRepository;
        this.contratRepository = contratRepository;
    }

    @Transactional(readOnly = true)
    public List<FormuleResponse> findAll() {
        return formuleRepository.findAll().stream().map(PolicyMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FormuleResponse findById(Long id) {
        return PolicyMapper.toResponse(getFormule(id));
    }

    public FormuleResponse create(FormuleRequest request) {
        if (formuleRepository.existsByNomIgnoreCase(request.nom().trim())) {
            throw new ConflictException("A formule named '" + request.nom() + "' already exists");
        }
        return PolicyMapper.toResponse(formuleRepository.save(PolicyMapper.toEntity(request)));
    }

    public FormuleResponse update(Long id, FormuleRequest request) {
        Formule formule = getFormule(id);
        if (formuleRepository.existsByNomIgnoreCaseAndIdNot(request.nom().trim(), id)) {
            throw new ConflictException("A formule named '" + request.nom() + "' already exists");
        }
        PolicyMapper.updateEntity(formule, request);
        return PolicyMapper.toResponse(formuleRepository.saveAndFlush(formule));
    }

    /** Une formule utilisee par au moins un contrat ne peut pas etre supprimee. */
    public void delete(Long id) {
        Formule formule = getFormule(id);
        if (contratRepository.existsByFormuleId(id)) {
            throw new ConflictException("Formule " + id + " is used by contrats; it cannot be deleted");
        }
        formuleRepository.delete(formule);
    }

    Formule getFormule(Long id) {
        return formuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formule", id));
    }
}
