package com.mulhermais.chatbot.repository;

import com.mulhermais.chatbot.model.ServiceType;
import com.mulhermais.chatbot.model.Volunteer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {
    List<Volunteer> findByServiceTypeAndRemoteTrueOrderByName(ServiceType serviceType);

    List<Volunteer> findByServiceTypeAndCityIdOrderByName(ServiceType serviceType, Long cityId);
}
