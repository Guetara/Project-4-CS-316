import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.sql.Connection;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TCPServer {
    public static void main(String[] args) throws Exception {
        ServerSocketChannel listenChannel = ServerSocketChannel.open();
        listenChannel.bind(new InetSocketAddress(3000));
        ExecutorService es = Executors.newFixedThreadPool(4);

        es.submit(new ConnectionAcceptingTask(listenChannel, es));

        Scanner keyboard = new Scanner(System.in);

        while(true) {
            if (keyboard.nextLine().equals("Q")) {
                listenChannel.close();
                es.shutdown();
                break;
            }
            else {
                System.out.println("Not an acceptable input");
            }
        }
    }

    static class ConnectionAcceptingTask implements Runnable {
        private ServerSocketChannel listenChannel;
        private ExecutorService es;

        public ConnectionAcceptingTask(ServerSocketChannel listenChannel, ExecutorService es) {
            this.listenChannel = listenChannel;
            this.es = es;
        }

        public void run() {
            while (true) {
                try {
                    SocketChannel serveChannel = listenChannel.accept();
                    ByteBuffer buffer = ByteBuffer.allocate(1024);
                    int bytesRead = serveChannel.read(buffer);
                    buffer.flip();
                    byte[] a = new byte[2];
                    buffer.get(a);
                    String command = new String(a);

                    switch (command) {
                        case "Li":
                            String fileNameList = "";
                            File folder = new File("ServerFiles");
                            File[] listOfFiles = folder.listFiles();
                            if (listOfFiles != null) {
                                for (File file : listOfFiles) {
                                    if (file.isFile()) {
                                        fileNameList += file.getName() + "~";
                                    }
                                }
                            } else {
                                System.out.println("The specified folder does not exist or is not a directory.");
                            }
                            ByteBuffer buffer1 = ByteBuffer.wrap(fileNameList.getBytes());
                            serveChannel.write(buffer1);
                            serveChannel.close();
                            break;
                        case "De":
                            String status = "";
                            ByteBuffer statusCode;
                            byte[] b = new byte[bytesRead - 2];
                            buffer.get(b);
                            String fileName = new String(b);
                            File fileToDelete = new File("ServerFiles/" + fileName);
                            boolean deleted = fileToDelete.delete();
                            if (deleted) {
                                status = "S";
                            } else {
                                status = "F";
                            }
                            statusCode = ByteBuffer.wrap(status.getBytes());
                            serveChannel.write(statusCode);
                            serveChannel.close();
                            break;
                        case "Re":
                            String renameStatus;
                            ByteBuffer renameStatusCode;
                            byte[] c = new byte[bytesRead -2];
                            buffer.get(c);
                            String initialString = new String(c);

                            String[] fileNameAndNewName = initialString.split("~");
                            String fileToBeRenamed = fileNameAndNewName[0];
                            String newName = fileNameAndNewName[1];

                            File fileToRename = new File("ServerFiles/" + fileToBeRenamed);
                            File renamedFile = new File("ServerFiles/" + newName);

                            boolean renamed = fileToRename.renameTo(renamedFile);

                            if(renamed) {
                                renameStatus = "S";
                            }
                            else {
                                renameStatus = "F";
                            }
                            renameStatusCode = ByteBuffer.wrap(renameStatus.getBytes());

                            serveChannel.write(renameStatusCode);
                            serveChannel.close();
                            break;
                        case "Do":
                            es.submit(new DownloadTask(serveChannel, buffer, bytesRead));
                            break;
                        case "Up":
                            es.submit(new UploadTask(serveChannel, buffer, bytesRead));
                            break;
                        default:
                            serveChannel.close();
                            break;
                    }
                } catch(IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    static class UploadTask implements Runnable {
        private SocketChannel serveChannel;
        private ByteBuffer buffer;
        private int bytesRead;

        public UploadTask(SocketChannel serveChannel, ByteBuffer buffer, int bytesRead) {
            this.serveChannel = serveChannel;
            this.buffer = buffer;
            this.bytesRead = bytesRead;
        }

        public void run() {
            String status;
            ByteBuffer statusCode;
            byte[] a = new byte[bytesRead - 2];
            buffer.get(a);
            String fileToUploadName = new String(a);

            try {

                FileOutputStream fs2 = new FileOutputStream("ServerFiles/" + fileToUploadName, true);
                FileChannel fc2 = fs2.getChannel();
                ByteBuffer fileContent2 = ByteBuffer.allocate(1024);
                while (serveChannel.read(fileContent2) >= 0) {
                    fileContent2.flip();
                    fc2.write(fileContent2);
                    fileContent2.clear();
                }
                fs2.close();
            } catch(IOException e) {
                throw new RuntimeException(e);
            }

            File testFile = new File("ServerFiles/" + fileToUploadName);

            boolean uploaded = testFile.exists();

            if(uploaded) {
                status = "S";
            }
            else {
                status = "F";
            }

            statusCode = ByteBuffer.wrap(status.getBytes());
            try {
                serveChannel.write(statusCode);
                serveChannel.close();
            } catch(IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    static class DownloadTask implements Runnable {
        private SocketChannel serveChannel;
        private ByteBuffer buffer;
        private int bytesRead;

        public DownloadTask(SocketChannel serveChannel, ByteBuffer buffer, int bytesRead) {
            this.serveChannel = serveChannel;
            this.buffer = buffer;
            this.bytesRead = bytesRead;
        }

        public void run(){
            byte[] d = new byte[bytesRead - 2];
            buffer.get(d);
            String fileToDownloadName = new String(d);

            File fileToDownload = new File("ServerFiles/" + fileToDownloadName);
            try {
                FileInputStream fs = new FileInputStream(fileToDownload);
                FileChannel fc = fs.getChannel();
                ByteBuffer fileContent = ByteBuffer.allocate(1024);
                int byteRead = 0;
                do {
                    byteRead = fc.read(fileContent);
                    fileContent.flip();
                    serveChannel.write(fileContent);
                    fileContent.clear();
                } while (byteRead >= 0);
                fc.close();
                serveChannel.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}