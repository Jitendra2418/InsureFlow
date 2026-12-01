package com.insureflow.api.service;

import com.insureflow.api.support.Env;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;

@Service
public class ClaimDocumentStorage {
    private final String bucket = Env.require("S3_BUCKET");
    private final S3Presigner presigner;
    private final S3Client s3;

    public ClaimDocumentStorage() {
        Region region = Region.of(Env.get("AWS_REGION", "us-east-1"));
        this.presigner = S3Presigner.builder().region(region).build();
        this.s3 = S3Client.builder().region(region).build();
    }

    public String presignedUploadUrl(String key, String contentType, long size) {
        PutObjectRequest object = PutObjectRequest.builder()
                .bucket(bucket).key(key).contentType(contentType).contentLength(size).build();
        PutObjectPresignRequest request = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10)).putObjectRequest(object).build();
        PresignedPutObjectRequest result = presigner.presignPutObject(request);
        return result.url().toString();
    }

    public String presignedDownloadUrl(String key, String fileName) {
        GetObjectRequest object = GetObjectRequest.builder()
                .bucket(bucket).key(key)
                .responseContentDisposition("attachment; filename=\"" + fileName.replaceAll("[\\\"\\r\\n]", "_") + "\"")
                .build();
        GetObjectPresignRequest request = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(10)).getObjectRequest(object).build();
        PresignedGetObjectRequest result = presigner.presignGetObject(request);
        return result.url().toString();
    }

    public byte[] downloadBytes(String key) {
        return s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray();
    }
}
