package com.app;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Iterator;
import javax.imageio.*;
import javax.imageio.stream.ImageOutputStream;

@WebServlet("/compress")
@MultipartConfig
public class CompressServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String sizeParam = request.getParameter("size");
        Part filePart = request.getPart("image");

        if (sizeParam == null || filePart == null || filePart.getSize() == 0) {
            response.getWriter().println("Error: Form data missing");
            return;
        }

        try {
            int targetKB = Integer.parseInt(sizeParam);
            BufferedImage originalImage = ImageIO.read(filePart.getInputStream());
            
            if (originalImage == null) throw new IOException("Invalid image file");

                                                                                 // Image standard RGB ma convert
            BufferedImage rgbImage = new BufferedImage(
                originalImage.getWidth(), 
                originalImage.getHeight(), 
                BufferedImage.TYPE_INT_RGB
            );
            Graphics2D g = rgbImage.createGraphics();
            g.drawImage(originalImage, 0, 0, null);
            g.dispose();

           
            byte[] compressedData = compressUntilSize(rgbImage, targetKB);
            
            response.setContentType("image/jpeg");
            response.setHeader("Content-Disposition", "attachment; filename=compressed.jpg");
            response.getOutputStream().write(compressedData);
            
        } catch (Exception e) {
            response.getWriter().println("Compression failed: " + e.getMessage());
        }
    }

    public static byte[] compressUntilSize(BufferedImage image, int targetKB) throws IOException {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        ImageWriter writer = writers.next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);

        float quality = 1.0f;
        byte[] lastGoodResult = null;

                                                                                // Loop sab se low quality target garnu ko lagi
        while (quality > 0.01f) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                param.setCompressionQuality(quality);
                writer.write(null, new IIOImage(image, null, null), param);
            }
            
            byte[] currentData = baos.toByteArray();
            lastGoodResult = currentData;                                       // Store the current attempt

                                                                        
            if (currentData.length / 1024 <= targetKB) {
                writer.dispose();
                return currentData;
            }
            
            quality -= 0.05f;                                                   // Drop quality 
        }
        
        writer.dispose();
                                                                                 // Returns
        return lastGoodResult;
    }
}