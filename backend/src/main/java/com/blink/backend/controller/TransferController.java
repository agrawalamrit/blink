package com.blink.backend.controller;

import com.blink.backend.entity.Transfer;
import com.blink.backend.service.TransferService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.blink.backend.service.FileStorageService;
import com.blink.backend.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/transfers")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "https://blink-frontend-five.vercel.app",
    "https://www.blinkpro.in",
    "https://blinkpro.in"
})
public class TransferController
{
    private final TransferService transferService;
    private final RateLimitService rateLimitService;
    private final FileStorageService fileStorageService;

    public TransferController(
    TransferService transferService,
    RateLimitService rateLimitService,
    FileStorageService fileStorageService
    )
    {
        this.transferService = transferService;
        this.rateLimitService = rateLimitService;
        this.fileStorageService = fileStorageService;
    }

    @PostMapping
    public ResponseEntity<CreateTransferResponse> createTransfer(
        @RequestBody CreateTransferRequest request
    )
    {
        Transfer transfer = transferService.createTextTransfer(
            request.content()
        );

        CreateTransferResponse response = new CreateTransferResponse(
            transfer.getToken(),
            "/" + transfer.getToken(),
            transfer.getExpiresAt()
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    @PostMapping("/file")
    public ResponseEntity<CreateTransferResponse> createFileTransfer(
        @RequestParam("file") MultipartFile file
    ) throws IOException
    {
        Transfer transfer = transferService.createFileTransfer(file);

        CreateTransferResponse response = new CreateTransferResponse(
            transfer.getToken(),
            "/" + transfer.getToken(),
            transfer.getExpiresAt()
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    @GetMapping("/{token}")
    public ResponseEntity<RetrieveTransferResponse> getTransfer(
        @PathVariable String token,
        HttpServletRequest request
    )
    {
        String ip = request.getRemoteAddr();

        if(!rateLimitService.allowRequest(ip))
        {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Try again in a minute."
            );
        }

        Transfer transfer = transferService.getActiveTransfer(token);

        RetrieveTransferResponse response = new RetrieveTransferResponse(
            transfer.getToken(),
            transfer.getContentType(),
            transfer.getTextContent(),
            transfer.getExpiresAt()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{token}/download")
    public ResponseEntity<Resource> downloadFile(
        @PathVariable String token,
        HttpServletRequest request
    ) throws IOException
    {
        String ip = request.getRemoteAddr();

        if(!rateLimitService.allowRequest(ip))
        {
            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Try again in a minute."
            );
        }

        Transfer transfer = transferService.getActiveFileTransfer(token);

        Path filePath = fileStorageService.getFile(
            transfer.getFilePath()
        );

        Resource resource = new UrlResource(filePath.toUri());

        if(!resource.exists() || !resource.isReadable())
        {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File not found"
            );
        }

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" +
                transfer.getOriginalFilename().replace("\"", "") + "\""
            )
            .body(resource);
    }

    public record CreateTransferRequest(String content)
    {
    }

    public record CreateTransferResponse(
        String token,
        String path,
        java.time.Instant expiresAt
    )
    {
    }

    public record RetrieveTransferResponse(
        String token,
        String contentType,
        String content,
        java.time.Instant expiresAt
    )
    {
    }
}
