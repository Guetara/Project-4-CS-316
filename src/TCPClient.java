import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SocketChannel;
import java.util.Scanner;

public class TCPClient {
    public static void main(String[] args) throws Exception {
        if(args.length != 2) {
            System.out.println("Please provide <serverIP> and <serverPort>");
        }

        int command = 0;
        Scanner keyboard = new Scanner(System.in);
        int serverPort = Integer.parseInt(args[1]);

        while(command != 6) {
            System.out.println("""
                    Enter one of the following numbers
                    
                    1. List all files
                    2. Delete a file
                    3. Rename a file
                    4. Download a file
                    5. Upload a file
                    6. Exit
                    """);
            String userInput = keyboard.nextLine();

            try {
                command = Integer.parseInt(userInput);
            } catch (NumberFormatException e) {
                command = 0;
            }
            SocketChannel channel = SocketChannel.open();
            channel.connect(new InetSocketAddress(args[0], serverPort));
            ByteBuffer bytesToServer;
            ByteBuffer statusCode;
            String statusString;

            switch (command) {
                case 1:
                    String listHeader = "Li";
                    bytesToServer = ByteBuffer.wrap(listHeader.getBytes());
                    channel.write(bytesToServer);
                    channel.shutdownOutput();

                    ByteBuffer listBuffer = ByteBuffer.allocate(1024);
                    int bytesRead = channel.read(listBuffer);
                    channel.close();
                    listBuffer.flip();
                    byte[] a = new byte[bytesRead];
                    listBuffer.get(a);
                    String initialString = new String(a);
                    String[] listOfFileNames = initialString.split("~");

                    for(String fileName : listOfFileNames) {
                        System.out.println(fileName);
                    }
                    System.out.println();
                    break;
                case 2:
                    System.out.println("Please enter the file you wish to delete");
                    String deleteString = "De" + keyboard.nextLine();
                    bytesToServer = ByteBuffer.wrap(deleteString.getBytes());
                    channel.write(bytesToServer);
                    channel.shutdownOutput();

                    statusCode = ByteBuffer.allocate(1);
                    channel.read(statusCode);
                    channel.close();
                    statusCode.flip();
                    byte[] b = new byte[1];
                    statusCode.get(b);
                    statusString = new String(b);

                    if(statusString.equals("S")) {
                        System.out.println("Delete successful");
                    }
                    else {
                        System.out.println("Delete unsuccessful");
                    }
                    System.out.println();
                    break;
                case 3:
                    System.out.println("Please enter the file you wish to rename");
                    String fileToBeRenamed = keyboard.nextLine();

                    System.out.println("Please enter the new name of your file");
                    String newName = keyboard.nextLine();

                    String renameString = "Re" + fileToBeRenamed + "~" + newName;
                    bytesToServer = ByteBuffer.wrap(renameString.getBytes());
                    channel.write(bytesToServer);
                    channel.shutdownOutput();

                    statusCode = ByteBuffer.allocate(1);
                    channel.read(statusCode);
                    channel.close();
                    statusCode.flip();
                    byte[] c = new byte[1];
                    statusCode.get(c);
                    statusString = new String(c);

                    if(statusString.equals("S")) {
                        System.out.println("Rename successful");
                    }
                    else {
                        System.out.println("Rename unsuccessful");
                    }
                    System.out.println();
                    break;
                case 4:
                    System.out.println("Enter the file you wish to download: ");
                    String fileToDownload = keyboard.nextLine();

                    String downloadString = "Do" + fileToDownload;
                    bytesToServer = ByteBuffer.wrap(downloadString.getBytes());
                    channel.write(bytesToServer);
                    channel.shutdownOutput();

                    FileOutputStream fs = new FileOutputStream("ClientFiles/" + fileToDownload, true);
                    FileChannel fc = fs.getChannel();
                    ByteBuffer fileContent = ByteBuffer.allocate(1024);
                    while(channel.read(fileContent) >= 0) {
                        fileContent.flip();
                        fc.write(fileContent);
                        fileContent.clear();
                    }
                    fs.close();
                    channel.close();
                    System.out.println();
                    break;
                case 5:
                    System.out.println("Enter the file you wish to upload: ");
                    String fileToUpload = keyboard.nextLine();

                    String uploadString = "Up" + fileToUpload;
                    bytesToServer = ByteBuffer.wrap(uploadString.getBytes());
                    channel.write(bytesToServer);

                    File uploadFile = new File("ClientFiles/" + fileToUpload);
                    FileInputStream uploadFileStream = new FileInputStream(uploadFile);
                    FileChannel uploadFileChannel = uploadFileStream.getChannel();
                    ByteBuffer uploadFileContent = ByteBuffer.allocate(1024);
                    int byteRead = 0;
                    do {
                        byteRead = uploadFileChannel.read(uploadFileContent);
                        uploadFileContent.flip();
                        channel.write(uploadFileContent);
                        uploadFileContent.clear();
                    }while(byteRead >= 0);
                    channel.shutdownOutput();
                    uploadFileChannel.close();

                    statusCode = ByteBuffer.allocate(1);
                    channel.read(statusCode);
                    channel.close();
                    statusCode.flip();
                    byte[] d = new byte[1];
                    statusCode.get(d);
                    statusString = new String(d);

                    if(statusString.equals("S")) {
                        System.out.println("Upload successful");
                    }
                    else {
                        System.out.println("Upload unsuccessful");
                    }
                    System.out.println();
                    break;
                case 6:
                    channel.close();
                    break;
                default:
                    System.out.println("Please enter a valid command number");
            }

        }
    }
}