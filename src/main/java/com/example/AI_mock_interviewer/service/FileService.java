package com.example.AI_mock_interviewer.service;

import com.example.AI_mock_interviewer.exception.AppException;
import com.example.AI_mock_interviewer.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@Slf4j
public class FileService {
    public String extractTextFromPdf(MultipartFile file) {
        if (file.isEmpty() || !file.getContentType().equals("application/pdf")) {
            throw new AppException(ErrorCode.FILE_READ_ERROR);
        }

        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String parsedText = stripper.getText(document);

            // Xóa bớt các khoảng trắng thừa, dấu xuống dòng liên tục để tối ưu token cho AI
            return parsedText.replaceAll("(?m)^[ \t]*\r?\n", "").trim();

        } catch (IOException e) {
            log.error("Lỗi khi đọc file PDF: ", e);
            throw new AppException(ErrorCode.FILE_READ_ERROR);
        }
    }
}
