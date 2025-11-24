package com.example;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class MyThread extends Thread {
    Socket s;

    public MyThread(Socket s) {
        this.s = s;
    }

    public void run() {
        try {

            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true);
            
            String line;
            do {
                line = in.readLine();
                System.out.println(line);
            } while (!line.isEmpty());
            String response = "nagger";

            out.println("HTTP/1.1 200 OK\r\nContent-Length: "
                    + response.length() + "\r\n" +
                    "Content-Type: text/plain \r\n\r\n" + response);

            out.flush();

            s.close();
                    

        } catch (Exception e) {

        }
    }

}
