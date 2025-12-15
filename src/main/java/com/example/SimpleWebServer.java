package com.example;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

public class SimpleWebServer {
    private static final int PORT = 8080;
    private static final String DOCUMENT_ROOT = "htdocs";
    
    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Server in ascolto sulla porta " + PORT);
        
        while (true) {
            Socket clientSocket = serverSocket.accept();
            new Thread(() -> handleRequest(clientSocket)).start();
        }
    }
    private static void handleRequest(Socket clientSocket) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
             PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
             DataOutputStream outBinary = new DataOutputStream(clientSocket.getOutputStream())) {
             
            String requestLine = in.readLine();
            if (requestLine == null || !requestLine.matches("^(GET|HEAD|POST) .+ HTTP/1.1$")) {
                sendResponse(out, 400, "Bad Request", "");
                return;
            }

            String[] requestParts = requestLine.split(" ");
            String method = requestParts[0];
            String path = requestParts[1];
            String version = requestParts[2];

            int contentLength = 0;

            String header;
            while ((header = in.readLine()) != null && !header.isEmpty()) {
                if (header.startsWith("Content-Length:")) {
                    contentLength = Integer.parseInt(header.split(":")[1].trim());
                }
            }

            String body = "";
            if (method.equals("POST")) {
                body = readBody(in, contentLength);
            }

            switch (method) {
                case "GET":
                    handleGETRequest(path, out, outBinary);
                    break;
                case "HEAD":
                    handleHEADRequest(path, out);
                    break;
                case "POST":
                    handlePOSTRequest(out, body);
                    break;
                default:
                    sendResponse(out, 405, "Method Not Allowed", "");
                    break;
            }

            logRequest(clientSocket, method, path, 200, "Mozilla", contentLength);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void handleGETRequest(String path, PrintWriter out, DataOutputStream outBinary) throws IOException {
        path = sanitizePath(path);
        
        if (Files.isDirectory(Paths.get(DOCUMENT_ROOT + path))) {
            if (!path.endsWith("/")) {
                sendResponse(out, 302, "Found", "Location: " + path + "/");
                return;
            }
        }
        
        if (path.endsWith("/")) {
            path += "index.html";
        }

        File file = new File(DOCUMENT_ROOT + path);
        if (file.exists() && file.isFile()) {
            sendFile(file, outBinary);
            sendResponse(out, 200, "OK", "Content-Type: " + getContentType(file));
        } else {
            File notFoundFile = new File(DOCUMENT_ROOT + "/404.html");
            if (notFoundFile.exists()) {
                sendFile(notFoundFile, outBinary);
                sendResponse(out, 404, "Not Found", "Content-Type: " + getContentType(notFoundFile));
            } else {
                sendResponse(out, 404, "Not Found", "File not found");
            }
        }
    }

    private static void handleHEADRequest(String path, PrintWriter out) throws IOException {
        File file = new File(DOCUMENT_ROOT + path);
        if (file.exists() && file.isFile()) {
            sendResponse(out, 200, "OK", "Content-Type: " + getContentType(file));
        } else {
            sendResponse(out, 404, "Not Found", "File not found");
        }
    }

    private static void handlePOSTRequest(PrintWriter out, String body) throws IOException {
        String htmlResponse = "<html><body><h1>Echo POST</h1><p>" + body + "</p></body></html>";
        sendResponse(out, 200, "OK", "Content-Type: text/html");
        out.println(htmlResponse);
    }

    private static void sendResponse(PrintWriter out, int statusCode, String statusMessage, String headers) {
        out.println("HTTP/1.1 " + statusCode + " " + statusMessage);
        out.println(headers);
        out.println();
    }

    private static String readBody(BufferedReader in, int contentLength) throws IOException {
        char[] buffer = new char[contentLength];
        int bytesRead = 0;
        while (bytesRead < contentLength) {
            int n = in.read(buffer, bytesRead, contentLength - bytesRead);
            if (n == -1) break;
            bytesRead += n;
        }
        return new String(buffer, 0, bytesRead);
    }

    private static void sendFile(File file, DataOutputStream outBinary) throws IOException {
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                outBinary.write(buffer, 0, bytesRead);
            }
        }
    }

    private static String getContentType(File file) {
        String fileName = file.getName();
        if (fileName.endsWith(".html")) return "text/html";
        if (fileName.endsWith(".css")) return "text/css";
        if (fileName.endsWith(".js")) return "application/javascript";
        if (fileName.endsWith(".png")) return "image/png";
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    private static String sanitizePath(String path) {
        return path.replace("..", "").replace("//", "/");
    }

    private static void logRequest(Socket clientSocket, String method, String path, int status, String userAgent, int bytesSent) throws IOException {
        String logLine = clientSocket.getInetAddress() + " " + method + " " + path + " " + status + " " + userAgent + " " + bytesSent;
        try (FileWriter logFile = new FileWriter("server.log", true)) {
            logFile.write(logLine + "\n");
        }
    }
   
}
