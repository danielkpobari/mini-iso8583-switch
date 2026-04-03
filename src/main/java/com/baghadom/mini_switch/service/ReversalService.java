package com.baghadom.mini_switch.service;

import com.baghadom.mini_switch.iso.IsoFieldExtractor;
import com.baghadom.mini_switch.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReversalService {

    private final IsoFieldExtractor extractor;
    private final TransactionRepository repository;

    public ISOMsg process(ISOMsg request) throws ISOException {
        String stan = extractor.getStan(request);

        repository.findByStan(stan).ifPresent(txn -> {
            txn.setReversed(true);
            repository.save(txn);
        });

        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI("0410");
        response.set(39, "00");
        return response;
    }
}
