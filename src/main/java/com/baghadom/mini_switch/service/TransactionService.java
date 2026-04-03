package com.baghadom.mini_switch.service;

import com.baghadom.mini_switch.domain.Transaction;
import com.baghadom.mini_switch.iso.IsoFieldExtractor;
import com.baghadom.mini_switch.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final IsoFieldExtractor extractor;
    private final TransactionRepository repository;

    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 500))
    public ISOMsg process(ISOMsg request) throws ISOException {
        String pan = extractor.getPan(request);
        String amount = extractor.getAmount(request);
        String stan = extractor.getStan(request);

        String responseCode = decide(amount);

        repository.save(new Transaction(pan, amount, stan, responseCode));

        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI("0210");
        response.set(39, responseCode);
        return response;
    }

    private String decide(String amount) {
        return Integer.parseInt(amount) < 100000 ? "00" : "51";
    }
}
