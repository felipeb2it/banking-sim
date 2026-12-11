package com.bankingsim.pix.charge;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PixChargeRepository extends JpaRepository<PixCharge, UUID> {

    Optional<PixCharge> findByTxid(String txid);
}
