package com.blink.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService
{
    private final Path storageDirectory = Paths.get(
        System.getProperty("user.home"),
        "blink-uploads"
    );

    public String storeFile(MultipartFile file) throws IOException
    {
        if(file == null || file.isEmpty())
        {
            throw new IllegalArgumentException("File cannot be empty");
        }

        Files.createDirectories(storageDirectory);

        String storedFilename = UUID.randomUUID().toString();

        Path destination = storageDirectory.resolve(storedFilename);

        Files.copy(file.getInputStream(), destination);

        return destination.toString();
    }

    public Path getFile(String filePath)
    {
        return Paths.get(filePath);
    }

    public void deleteFile(String filePath) throws IOException
    {
        if(filePath != null)
        {
            Files.deleteIfExists(getFile(filePath));
        }
    }
}