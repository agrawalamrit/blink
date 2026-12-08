package com.blink.backend.service;

import com.blink.backend.entity.Transfer;
import com.blink.backend.repository.TransferRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
//import java.util.HexFormat;

@Service
public class TransferService
{
    private final TransferRepository transferRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final FileStorageService fileStorageService;

    public TransferService(
    TransferRepository transferRepository,
    FileStorageService fileStorageService
    )
    {
        this.transferRepository = transferRepository;
        this.fileStorageService = fileStorageService;
    }

    private String generateToken()
    {
        String characters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

        String token;

        do
        {
            StringBuilder code = new StringBuilder();

            for(int i = 0; i < 4; i++)
            {
                int index = secureRandom.nextInt(characters.length());
                code.append(characters.charAt(index));
            }

            token = code.toString();
        }
        while(transferRepository.existsByToken(token));

        return token;
    }

    @Transactional
    public Transfer createTextTransfer(String text)
    {
        if(text == null || text.isBlank())
        {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Content cannot be empty"
            );
        }

        Instant now = Instant.now();

        Transfer transfer = new Transfer();

        transfer.setToken(generateToken());
        transfer.setContentType("TEXT");
        transfer.setTextContent(text);
        transfer.setCreatedAt(now);
        transfer.setExpiresAt(now.plusSeconds(120));

        return transferRepository.save(transfer);
    }

    @Transactional(readOnly = true)
    public Transfer getActiveTransfer(String token)
    {
        return transferRepository
            .findByTokenAndExpiresAtAfter(token, Instant.now())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Transfer not found or expired"
            ));
    }

    @Scheduled(fixedDelay = 30000)
    public void deleteExpiredTransfers()
    {
        List<Transfer> expiredTransfers =
            transferRepository.findAllByExpiresAtBefore(Instant.now());

        int deleted = 0;

        for(Transfer transfer : expiredTransfers)
        {
            try
            {
                if("FILE".equals(transfer.getContentType()))
                {
                    fileStorageService.deleteFile(transfer.getFilePath());
                }

                transferRepository.delete(transfer);
                deleted++;
            }
            catch(IOException e)
            {
                System.err.println(
                    "Could not delete expired file: " + transfer.getToken()
                );
            }
        }

        if(deleted > 0)
        {
            System.out.println("Deleted " + deleted + " expired transfers");
        }
    }

    @Transactional
    public Transfer createFileTransfer(MultipartFile file) throws IOException
    {
        if(file == null || file.isEmpty())
        {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File cannot be empty"
            );
        }

        String filePath = fileStorageService.storeFile(file);

        Instant now = Instant.now();

        Transfer transfer = new Transfer();

        transfer.setToken(generateToken());
        transfer.setContentType("FILE");
        transfer.setFilePath(filePath);
        transfer.setOriginalFilename(file.getOriginalFilename());
        transfer.setCreatedAt(now);
        transfer.setExpiresAt(now.plusSeconds(120));

        return transferRepository.save(transfer);
    }

    @Transactional(readOnly = true)
    public Transfer getActiveFileTransfer(String token)
    {
        Transfer transfer = getActiveTransfer(token);

        if(!"FILE".equals(transfer.getContentType()))
        {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This transfer does not contain a file"
            );
        }

        return transfer;
    }
}
