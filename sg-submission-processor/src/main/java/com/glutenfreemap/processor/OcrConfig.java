package com.glutenfreemap.processor;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

@Configuration
class OcrConfig {
    @Bean ITesseract tesseract(@Value("${tesseract.datapath:}") String datapath, @Value("${tesseract.language:spa}") String language) { Tesseract tesseract = new Tesseract(); if (!datapath.isBlank()) tesseract.setDatapath(datapath); tesseract.setLanguage(language); return tesseract; }
}
