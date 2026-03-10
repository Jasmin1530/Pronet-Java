import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;

public class ProNetApp extends Application {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/pronet?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    private TextField txtName, txtAge;
    
    // Separate fields for Private and Group chat
    private TextField privateInput, groupInput;
    private TextArea privateChatArea, groupChatArea, announcementLogArea;
    
    private ComboBox<String> cbUserType;
    private ImageView profilePic;
    private VBox skillsBox;
    private ToggleButton toggleUsers;
    private Label rmiStatsLabel; // RMI component
    
    // Private chat selection
    private ComboBox<User> privateChatUserSelect;
    private VBox groupUsersBox; // Promoted

    private ListView<User> userList;
    private String loggedInUser;
    private ObservableList<User> users = FXCollections.observableArrayList();

    private Connection conn;
    private ResultSet rs;
    private File imageFile;

    private ChatClient chatClient;
    private TabPane tabPane;
    private Tab profileTab, chatTab, groupTab, announceTab;

    private boolean isBroadcasting = false;

    @Override
    public void start(Stage stage) {

        Label title = new Label("ProNet");
        title.setStyle("-fx-font-size:28;-fx-text-fill:white;-fx-font-weight:bold;");
        Label sub = new Label("Professional Networking Platform");
        sub.setStyle("-fx-text-fill:#dbeafe;");

        VBox titleBox = new VBox(3, title, sub);
        titleBox.setPadding(new Insets(18));
        titleBox.setAlignment(Pos.CENTER_LEFT);
        titleBox.setStyle("-fx-background-color:#1f3c88;");

        toggleUsers = new ToggleButton("Show Users");
        styleToggle(toggleUsers);
        VBox.setMargin(toggleUsers, new Insets(10, 18, 10, 18));

        VBox topRegion = new VBox(titleBox, toggleUsers);
        topRegion.setStyle("-fx-background-color:white;");

        // Sidebar
        userList = new ListView<>(users);
        userList.setPrefWidth(200);
        userList.getSelectionModel().selectedItemProperty().addListener((obs,o,n)->{
            if(n!=null) loadUser(n.id);
        });

        VBox leftPanel = new VBox(new Label("Users"), userList);
        leftPanel.setPadding(new Insets(10));
        leftPanel.setSpacing(8);
        leftPanel.setPrefWidth(220);
        leftPanel.setStyle("-fx-background-color:#f1f5f9; -fx-border-color:#d1d5db;");
        leftPanel.setVisible(false);

        // Custom Cell Factory for Online Status
        userList.setCellFactory(lv -> new ListCell<User>() {
            private final javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(5);
            private final Label label = new Label();
            private final HBox box = new HBox(8, dot, label);
            {
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    label.setText(item.name);
                    // Bind the dot color to the online property
                    dot.fillProperty().bind(javafx.beans.binding.Bindings.when(item.onlineProperty())
                        .then(javafx.scene.paint.Color.LIMEGREEN)
                        .otherwise(javafx.scene.paint.Color.GRAY));
                    setGraphic(box);
                }
            }
        });

        // Profile Panel
        profilePic = new ImageView();
        profilePic.setFitWidth(130);
        profilePic.setFitHeight(130);
        profilePic.setPreserveRatio(true);
        profilePic.setStyle("-fx-border-color:#c7d2fe; -fx-border-width:2;");

        Button btnUpload = new Button("Change Photo");
        style(btnUpload);

        VBox profilePanel = new VBox(12, profilePic, btnUpload);
        profilePanel.setAlignment(Pos.TOP_CENTER);

        // Form
        txtName = new TextField();
        txtAge = new TextField();
        cbUserType = new ComboBox<>();
        cbUserType.getItems().addAll("Standard User","Premium User");

        skillsBox = new VBox(6, new CheckBox("Java"), new CheckBox("Python"), new CheckBox("SQL"), new CheckBox("C++"));

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.add(new Label("Name"),0,0);
        form.add(txtName,1,0);
        form.add(new Label("Age"),0,1);
        form.add(txtAge,1,1);
        form.add(new Label("User Type"),0,2);
        form.add(cbUserType,1,2);
        form.add(new Label("Skills"),0,3);
        form.add(skillsBox,1,3);

        VBox formCard = new VBox(form);
        formCard.setPadding(new Insets(20));
        formCard.setStyle("-fx-background-color:white;-fx-border-color:#d1d5db;");

        HBox center = new HBox(20, profilePanel, formCard);
        center.setPadding(new Insets(20));

        // Action Buttons
        Button btnAdd = new Button("Add");
        Button btnUpdate = new Button("Update");
        Button btnGoToChat = new Button("Go to Chat");

        for(Button b: new Button[]{btnAdd,btnUpdate,btnGoToChat}) style(b);

        HBox actions = new HBox(12, btnAdd, btnUpdate, btnGoToChat);
        actions.setAlignment(Pos.CENTER);

        TextArea output = new TextArea();
        output.setPrefHeight(100);
        output.setEditable(false);

        VBox profileContent = new VBox(10, center, actions, output);

        // --- Private Chat Tab ---
        privateChatArea = new TextArea();
        privateChatArea.setEditable(false);
        privateChatArea.setPrefHeight(300);
        
        privateInput = new TextField();
        Button btnSendPrivate = new Button("Send");
        style(btnSendPrivate);
        
        Button btnBackPrivate = new Button("Back");
        style(btnBackPrivate);

        privateChatUserSelect = new ComboBox<>(users);
        privateChatUserSelect.setPromptText("Select User");

        HBox privateBottom = new HBox(10, privateInput, btnSendPrivate);
        HBox privateTop = new HBox(10, btnBackPrivate, new Label("Chat with:"), privateChatUserSelect);
        privateTop.setAlignment(Pos.CENTER_LEFT);

        VBox privateChatPane = new VBox(10, privateTop, privateChatArea, privateBottom);
        privateChatPane.setPadding(new Insets(15));

        // --- Group Chat Tab ---
        groupChatArea = new TextArea();
        groupChatArea.setEditable(false);
        groupChatArea.setPrefHeight(300);

        groupInput = new TextField();
        Button btnSendGroup = new Button("Send");
        style(btnSendGroup);
        
        Button btnBackGroup = new Button("Back");
        style(btnBackGroup);
        
        // Restore User Selection for Group Chat
        groupUsersBox = new VBox(5); // Now using class field
        ScrollPane groupUsersScroll = new ScrollPane(groupUsersBox);
        groupUsersScroll.setPrefHeight(150);
        groupUsersScroll.setFitToWidth(true);
        
        Button btnRefreshGroupUsers = new Button("Refresh Users");
        style(btnRefreshGroupUsers);
        
        btnRefreshGroupUsers.setOnAction(e -> refreshGroupUsers());

        HBox groupBottom = new HBox(10, groupInput, btnSendGroup);
        HBox groupTop = new HBox(10, btnBackGroup, new Label("Group Chat"), btnRefreshGroupUsers);
        groupTop.setAlignment(Pos.CENTER_LEFT);

        VBox groupChatPane = new VBox(10, groupTop, new Label("Select Recipients (Optional):"), groupUsersScroll, groupChatArea, groupBottom);
        groupChatPane.setPadding(new Insets(15));
        
        // --- Announcements Tab ---
        announcementLogArea = new TextArea();
        announcementLogArea.setEditable(false);
        announcementLogArea.setPrefHeight(300);
        
        rmiStatsLabel = new Label("Total Users (via RMI): Not Fetched");
        rmiStatsLabel.setStyle("-fx-font-weight:bold;-fx-text-fill:#1f3c88;");
        
        Button btnRmiRefresh = new Button("Refresh RMI Stats");
        style(btnRmiRefresh);
        btnRmiRefresh.setOnAction(e -> updateRMIStats());

        VBox rmiBox = new VBox(5, rmiStatsLabel, btnRmiRefresh);
        rmiBox.setPadding(new Insets(10));
        rmiBox.setStyle("-fx-background-color:#e2e8f0; -fx-border-radius:5; -fx-background-radius:5;");

        VBox announcePane = new VBox(10, new Label("System Announcements"), announcementLogArea, new Label("Remote Stats (Java RMI)"), rmiBox);
        announcePane.setPadding(new Insets(15));

        // --- Tabs ---
        tabPane = new TabPane();
        profileTab = new Tab("Profile", profileContent);
        chatTab = new Tab("Private Chat", privateChatPane);
        groupTab = new Tab("Group Chat", groupChatPane);
        announceTab = new Tab("Announcements", announcePane);

        for(Tab t : new Tab[]{profileTab, chatTab, groupTab, announceTab}) t.setClosable(false);
        tabPane.getTabs().addAll(profileTab, chatTab, groupTab, announceTab);

        // Sidebar toggle
        toggleUsers.setOnAction(e -> leftPanel.setVisible(toggleUsers.isSelected()));

        // Nav Actions
        btnGoToChat.setOnAction(e -> {
            connectChat();
            tabPane.getSelectionModel().select(chatTab);
        });
        
        // Auto-connect when tabs are selected
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == chatTab || newTab == groupTab) {
                connectChat();
            }
        });
        
        btnBackPrivate.setOnAction(e -> tabPane.getSelectionModel().select(profileTab));
        btnBackGroup.setOnAction(e -> tabPane.getSelectionModel().select(profileTab));

        // DB Actions
        btnAdd.setOnAction(e -> insert(output));
        btnUpdate.setOnAction(e -> update(output));
        btnUpload.setOnAction(e -> uploadImage());

        // Chat Actions
        btnSendPrivate.setOnAction(e -> {
            if (chatClient == null) connectChat(); // Try to connect first
            if (chatClient == null) return; // Still null? connectChat showed the error.

            User target = privateChatUserSelect.getValue();
            String msg = privateInput.getText().trim();
            if (target == null) {
                showAlert("Please select a user to chat with.");
                return;
            }
            if (!msg.isEmpty()) {
                chatClient.sendPrivate(target.name, msg);
                privateChatArea.appendText("Me -> " + target.name + ": " + msg + "\n");
                privateInput.clear();
            }
        });

        btnSendGroup.setOnAction(e -> {
            if (chatClient == null) connectChat(); // Try to connect first
            if (chatClient == null) return;

            String msg = groupInput.getText().trim();
            if (!msg.isEmpty()) {
                chatClient.sendGroup(msg);
                groupChatArea.appendText("Me: " + msg + "\n");
                groupInput.clear();
            }
        });

        BorderPane main = new BorderPane();
        main.setTop(topRegion);
        main.setLeft(leftPanel);
        main.setCenter(tabPane);

        Scene scene = new Scene(main, 900, 650);
        stage.setScene(scene);
        stage.setTitle("ProNet - Professional Networking Platform");
        stage.setOnCloseRequest(e -> {
            if (chatClient != null) chatClient.close();
            isBroadcasting = false;
        });
        stage.show();

        initDB();
        loadUsers();

        new Thread(this::listenForAnnouncements).start();
        startBroadcasting();
    }

    // --- RMI CALLBACK IMPLEMENTATION ---
    private IClientCallback rmiCallback;
    private IUserService rmiService;

    private void setupRMI() {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            rmiService = (IUserService) registry.lookup("UserService");
            
            rmiCallback = new RMIClientCallback();
            rmiService.registerCallback(rmiCallback, loggedInUser);
            System.out.println("RMI Callback registered for " + loggedInUser);
            
            updateRMIStats();
        } catch (Exception e) {
            System.err.println("Rhythmic RMI Setup failed: " + e.getMessage());
        }
    }

    private void updateRMIStats() {
        new Thread(() -> {
            try {
                int count = rmiService.getActiveUserCount();
                Platform.runLater(() -> {
                    rmiStatsLabel.setText("Total Users (via RMI): " + count);
                    rmiStatsLabel.setStyle("-fx-font-weight:bold;-fx-text-fill:#16a34a;");
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    rmiStatsLabel.setText("RMI Syncing...");
                    rmiStatsLabel.setStyle("-fx-font-weight:bold;-fx-text-fill:#dc2626;");
                });
            }
        }).start();
    }

    class RMIClientCallback extends UnicastRemoteObject implements IClientCallback {
        protected RMIClientCallback() throws RemoteException { super(); }
        
        @Override
        public void receiveAlert(String msg) throws RemoteException {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("System Announcement");
                alert.setHeaderText("From Administrator");
                alert.setContentText(msg);
                alert.show();
            });
        }

        @Override
        public void updateUserStatus(String name, boolean online) throws RemoteException {
            Platform.runLater(() -> {
                for (User u : users) {
                    if (u.name.equals(name)) {
                        u.setOnline(online);
                        break;
                    }
                }
                updateRMIStats(); // Refresh count on changes
            });
        }
    }

    private void handleIncoming(String msg) {
        // Protocol: PRIVATE|sender|message  OR  GROUP|sender|message
        String[] parts = msg.split("\\|", 3);
        if (parts.length < 3) return;

        String type = parts[0];
        String sender = parts[1];
        String content = parts[2];

        Platform.runLater(() -> {
            if ("STATUS".equals(type)) {
                String user = parts[1];
                String status = parts[2];
                for (User u : users) {
                    if (u.name.equals(user)) {
                        u.setOnline("ONLINE".equals(status));
                        break;
                    }
                }
            } else if ("SYSTEM".equals(type)) {
                privateChatArea.appendText("⚠️ " + parts[1] + "\n");
            } else if ("PRIVATE".equals(type)) {
                privateChatArea.appendText(sender + ": " + content + "\n");
            } else if ("GROUP".equals(type)) {
                // Don't show if it's our own message (we already echoed it locally)
                if (!sender.equals(txtName.getText().trim())) {
                    groupChatArea.appendText(sender + ": " + content + "\n");
                }
            }
        });
    }

    private void listenForAnnouncements() {
        try (MulticastSocket socket = new MulticastSocket(6000)) {
            InetAddress group = InetAddress.getByName("230.0.0.1");
            socket.joinGroup(group);

            byte[] buf = new byte[1024];
            while (true) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                socket.receive(packet);
                String msg = new String(packet.getData(), 0, packet.getLength());
                Platform.runLater(() -> {
                     // Only log to Announcement Tab area
                     announcementLogArea.appendText("📢 " + msg + "\n");
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void startBroadcasting() {
        if(isBroadcasting) return;
        isBroadcasting = true;
        announcementLogArea.appendText("Broadcasting service started...\n");
        
        new Thread(() -> {
            try {
                DatagramSocket socket = new DatagramSocket();
                InetAddress group = InetAddress.getByName("230.0.0.1");
                int port = 6000;

                int maxCycles = 1;
                int count = 0;

                while (isBroadcasting && count < maxCycles) {
                    List<String> userList = getUsersFromDB(); 
                    for (String name : userList) {
                        String msg = "Hey " + name + "! There is an upcoming event. Don't miss it 🚀";
                        byte[] buffer = msg.getBytes();
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, group, port);
                        socket.send(packet);
                        
                        final String userName = name;
                        Platform.runLater(() -> announcementLogArea.appendText("Sent to " + userName + "\n"));
                        Thread.sleep(2000);
                    }
                    count++;
                    if (count < maxCycles) {
                        final int cycleCount = count;
                        Platform.runLater(() -> announcementLogArea.appendText("Cycle " + cycleCount + " complete. Waiting for next...\n"));
                        Thread.sleep(15000);
                    }
                }
                isBroadcasting = false;
                Platform.runLater(() -> announcementLogArea.appendText("Broadcasting session finished.\n"));
            } catch (Exception e) {
                isBroadcasting = false;
                Platform.runLater(() -> announcementLogArea.appendText("Broadcasting stopped: " + e.getMessage() + "\n"));
            }
        }).start();
    }

    // Removed fetchRMIStats - replaced by updateRMIStats() and Callbacks
    
    private void connectChat() {
        if(chatClient == null) {
            String myName = txtName.getText().trim();
            if (myName.isEmpty()) {
                showAlert("Please enter your name in the Profile tab before chatting!");
                tabPane.getSelectionModel().select(profileTab);
                return;
            }
            
            try {
                loggedInUser = myName;
                chatClient = new ChatClient(myName, this::handleIncoming);
                ((Stage)tabPane.getScene().getWindow()).setTitle("ProNet - Logged in as: " + myName);
                
                setupRMI(); // Initialize RMI Callbacks (Ideas B & C)
                
                // Refresh group checklist
                refreshGroupUsers();
                
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, "Could not connect to chat server (is it running?): " + e.getMessage()).show();
            }
        }
    }
    
    private void refreshGroupUsers() {
        if(groupUsersBox != null) {
             groupUsersBox.getChildren().clear();
             for(User u : users) {
                 // Don't add self? Checkbox for recipients.
                 CheckBox cb = new CheckBox(u.name);
                 cb.setUserData(u);
                 groupUsersBox.getChildren().add(cb);
             }
        }
    }
    
    private List<String> getUsersFromDB() {
         List<String> list = new ArrayList<>();
         try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT name FROM users")) {
             while (rs.next()) list.add(rs.getString("name"));
         } catch(Exception e) {}
         return list;
    }
    
    // ... Methods: initDB, loadUsers, loadUser, insert, update ...
    private void initDB(){
        try{
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(DB_URL,DB_USER,DB_PASS);
        }catch(Exception e){error(e);}
    }

    private void loadUsers(){
        try{
            users.clear();
            Statement st = conn.createStatement();
            ResultSet r = st.executeQuery("SELECT id, name, is_online FROM users");
            while(r.next()) {
                User u = new User(r.getInt(1), r.getString(2));
                u.setOnline(r.getInt(3) == 1);
                users.add(u);
            }
        }catch(Exception e){error(e);}
    }

    /**
     * Helper: Creates a Bean from the current values in the GUI.
     */
    private UserProfileBean getBeanFromUI() {
        UserProfileBean bean = new UserProfileBean();
        bean.setName(txtName.getText());
        try {
            bean.setExperienceYears(Integer.parseInt(txtAge.getText()));
        } catch (NumberFormatException e) {
            bean.setExperienceYears(0);
        }
        bean.setProfession(cbUserType.getValue());
        
        // Collect skills from checkboxes
        StringWriter sw = new StringWriter();
        for (Node node : skillsBox.getChildren()) {
            if (node instanceof CheckBox) {
                CheckBox cb = (CheckBox) node;
                if (cb.isSelected()) sw.append(cb.getText()).append(", ");
            }
        }
        String s = sw.toString();
        bean.setSkills(s.length() > 2 ? s.substring(0, s.length() - 2) : "");
        
        return bean;
    }

    /**
     * Helper: Updates the GUI fields using a Bean object.
     */
    private void updateUIFromBean(UserProfileBean bean) {
        txtName.setText(bean.getName());
        txtAge.setText(String.valueOf(bean.getExperienceYears()));
        cbUserType.setValue(bean.getProfession());
        
        // Update checkboxes
        String skills = bean.getSkills() != null ? bean.getSkills() : "";
        for (Node node : skillsBox.getChildren()) {
            if (node instanceof CheckBox) {
                CheckBox cb = (CheckBox) node;
                cb.setSelected(skills.contains(cb.getText()));
            }
        }
    }

    private void loadUser(int id){
        try{
            PreparedStatement ps = conn.prepareStatement("SELECT * FROM users WHERE id=?");
            ps.setInt(1,id);
            ResultSet rs = ps.executeQuery();
            if(rs.next()){
                // 1. Create the Bean from Database
                UserProfileBean bean = new UserProfileBean();
                bean.setUserId(rs.getInt("id"));
                bean.setName(rs.getString("name"));
                bean.setExperienceYears(rs.getInt("age"));
                bean.setProfession(rs.getString("usertype"));
                // Note: We'll assume skills are stored or handled as a string for now
                
                // 2. Update UI using the Bean
                updateUIFromBean(bean);

                // Handle Photo separately as it's a large blob
                byte[] img = rs.getBytes("photo");
                profilePic.setImage(img!=null?new Image(new ByteArrayInputStream(img)):null);
            }
        }catch(Exception e){error(e);}
    }
    
    // Updated insert/update to use the UserProfileBean
    private void insert(TextArea out){
        try{
            // 1. Get data as a Bean from UI
            UserProfileBean bean = getBeanFromUI();

            // 2. Save the Bean to DB
            PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users(name,age,usertype,photo) VALUES(?,?,?,?)");
            ps.setString(1, bean.getName());
            ps.setInt(2, bean.getExperienceYears());
            ps.setString(3, bean.getProfession());
            
            if(imageFile!=null) ps.setBinaryStream(4,new FileInputStream(imageFile)); 
            else ps.setNull(4,Types.BLOB);
            
            ps.executeUpdate();
            loadUsers();
            out.appendText("User '" + bean.getName() + "' added using Bean architecture!\n");
        }catch(Exception e){error(e);}
    }

    private void update(TextArea out){
        try{
            User u = userList.getSelectionModel().getSelectedItem();
            if(u==null) return;

            // 1. Get data as a Bean from UI
            UserProfileBean bean = getBeanFromUI();

            // 2. Save the Bean to DB
            PreparedStatement ps = conn.prepareStatement(
                "UPDATE users SET name=?,age=?,usertype=? WHERE id=?");
            ps.setString(1, bean.getName());
            ps.setInt(2, bean.getExperienceYears());
            ps.setString(3, bean.getProfession());
            ps.setInt(4, u.id);
            
            ps.executeUpdate();
            loadUsers();
            out.appendText("User '" + bean.getName() + "' updated using Bean architecture!\n");
        }catch(Exception e){error(e);}
    }


    private void uploadImage(){
        FileChooser fc = new FileChooser();
        imageFile = fc.showOpenDialog(null);
        if(imageFile!=null) profilePic.setImage(new Image(imageFile.toURI().toString()));
    }

    private void style(Button b){
        b.setStyle("-fx-background-color:#2563eb;-fx-text-fill:white;-fx-font-weight:bold;");
        b.setOnMouseEntered(e->b.setStyle("-fx-background-color:#1e40af;-fx-text-fill:white;"));
        b.setOnMouseExited(e->b.setStyle("-fx-background-color:#2563eb;-fx-text-fill:white;"));
    }

    private void styleToggle(ToggleButton b){
        String base = "-fx-background-color:#2563eb;-fx-text-fill:white;-fx-font-weight:bold;";
        String hover = "-fx-background-color:#1e40af;-fx-text-fill:white;";
        String selected = "-fx-background-color:#1d4ed8;-fx-text-fill:white;-fx-border-color:white;-fx-border-width:1;";
        
        b.setStyle(base);
        b.selectedProperty().addListener((obs, oldV, newV) -> {
            if (newV) b.setStyle(selected);
            else b.setStyle(base);
        });
        b.setOnMouseEntered(e -> { if(!b.isSelected()) b.setStyle(hover); });
        b.setOnMouseExited(e -> { if(!b.isSelected()) b.setStyle(base); else b.setStyle(selected); });
    }

    private void error(Exception e){
        Platform.runLater(()-> new Alert(Alert.AlertType.ERROR,e.getMessage()).show());
    }

    static class User{
        int id; String name; 
        private final javafx.beans.property.BooleanProperty online = new javafx.beans.property.SimpleBooleanProperty(false);
        User(int i,String n){id=i;name=n;}
        public String toString(){return name;}
        public boolean isOnline() { return online.get(); }
        public void setOnline(boolean val) { online.set(val); }
        public javafx.beans.property.BooleanProperty onlineProperty() { return online; }
    }

    private void showAlert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    public static void main(String[] args){launch(args);}    
}
