package com.plateful.delivery.config;

import com.plateful.delivery.model.DeliveryPartner;
import com.plateful.delivery.repo.DeliveryPartnerRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Profiles for the rider accounts created by the user service (rider1 ... rider6). */
@Component
public class PartnerSeeder implements ApplicationRunner {

    private static final String[] RIDERS = {"Ravi Kumar", "Mohammed Irfan", "Suresh Babu", "Manjunath Gowda",
            "Anil Yadav", "Pradeep Naik"};
    private static final String[] VEHICLES = {"Motorbike", "Scooter", "Motorbike", "Electric scooter", "Motorbike", "Scooter"};

    private final DeliveryPartnerRepository partners;

    public PartnerSeeder(DeliveryPartnerRepository partners) {
        this.partners = partners;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (partners.count() > 0) {
            return;
        }
        List<DeliveryPartner> batch = new ArrayList<>();
        for (int i = 0; i < RIDERS.length; i++) {
            DeliveryPartner partner = new DeliveryPartner();
            partner.setEmail("rider" + (i + 1) + "@plateful.in");
            partner.setName(RIDERS[i]);
            partner.setPhone("98450" + String.format("%05d", 10000 + (i + 100) * 137));
            partner.setVehicle(VEHICLES[i]);
            batch.add(partner);
        }
        partners.saveAll(batch);
    }
}
