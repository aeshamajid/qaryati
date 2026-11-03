
package com.qaryati.governorate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GovernorateService {

    private final GovernorateRepository governorateRepository;

    public GovernorateService(GovernorateRepository governorateRepository) {
        this.governorateRepository = governorateRepository;
    }

    @Transactional(readOnly = true)
    public List<GovernorateResponse> getAllGovernorates() {
        return governorateRepository.findAll()
                .stream()
                .map(governorate -> new GovernorateResponse(
                        governorate.getId(),
                        governorate.getNameAr(),
                        governorate.getNameEn()
                ))
                .toList();
    }


    @Transactional(readOnly = true)
    public GovernorateResponse getGovernorateById(Long id) {

        Governorate governorate = governorateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Governorate not found"
                ));

        return new GovernorateResponse(
                governorate.getId(),
                governorate.getNameAr(),
                governorate.getNameEn()
        );
    }

}
