package com.petpal.ui;

import com.petpal.model.Client;
import com.petpal.model.Page;
import com.petpal.model.Pet;
import com.petpal.service.ClientService;
import com.petpal.service.PetService;
import com.petpal.util.AppLogger;
import com.petpal.util.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;

/** Searchable, paginated client list with a pet detail table. */
public final class ClientsPetsPanel extends JPanel {
    private final ClientService clientService = new ClientService();
    private final PetService petService = new PetService();
    private final ClientTableModel clientTableModel = new ClientTableModel();
    private final PetTableModel petTableModel = new PetTableModel();
    private final JTable clientTable = createTable(clientTableModel);
    private final JTable petTable = createTable(petTableModel);
    private final JTextField searchField = new JTextField(24);
    private final JButton searchButton = button("Search", false);
    private final JButton addClientButton = button("Add client", true);
    private final JButton editClientButton = button("Edit", false);
    private final JButton deleteClientButton = button("Delete", false);
    private final JButton addPetButton = button("Add pet", true);
    private final JButton editPetButton = button("Edit", false);
    private final JButton deletePetButton = button("Delete", false);
    private final JButton previousButton = button("Previous", false);
    private final JButton nextButton = button("Next", false);
    private final JButton previousPetButton = button("Previous", false);
    private final JButton nextPetButton = button("Next", false);
    private final JLabel pageStatus = new JLabel(" ");
    private final JLabel petPageStatus = new JLabel(" ");
    private final JLabel loadStatus = new JLabel(" ");
    private final JLabel selectedClientName = new JLabel("Select a client");
    private final JLabel selectedClientContact = new JLabel(" ");
    private String currentQuery = "";
    private int currentPage;
    private long totalClients;
    private int petPage;
    private long totalPets;
    private Client selectedClient;
    private Pet selectedPet;
    private boolean suppressClientSelection;
    private boolean suppressPetSelection;
    private boolean clientLoading;
    private boolean petLoading;
    private long petLoadVersion;
    private boolean petQueryRunning;
    private Runnable queuedPetQuery;

    /** Builds the client and pet master-detail view. */
    public ClientsPetsPanel() {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        JPanel toolbar = createToolbar();
        add(toolbar, BorderLayout.NORTH);
        add(createMasterDetail(), BorderLayout.CENTER);

        clientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        petTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clientTable.getSelectionModel().addListSelectionListener(this::onClientSelectionChanged);
        petTable.getSelectionModel().addListSelectionListener(this::onPetSelectionChanged);
        searchButton.addActionListener(event -> searchClients());
        searchField.addActionListener(event -> searchClients());
        addClientButton.addActionListener(event -> openClientDialog(null));
        editClientButton.addActionListener(event -> openClientDialog(selectedClient));
        deleteClientButton.addActionListener(event -> deleteSelectedClient());
        addPetButton.addActionListener(event -> openPetDialog(null));
        editPetButton.addActionListener(event -> openPetDialog(selectedPet));
        deletePetButton.addActionListener(event -> deleteSelectedPet());
        previousButton.addActionListener(event -> {
            if (currentPage > 0) {
                currentPage--;
                loadClients(0);
            }
        });
        nextButton.addActionListener(event -> {
            if ((long) (currentPage + 1) * ClientService.PAGE_SIZE < totalClients) {
                currentPage++;
                loadClients(0);
            }
        });
        previousPetButton.addActionListener(event -> {
            if (petPage > 0 && selectedClient != null) {
                petPage--;
                loadPets(selectedClient, petPage, 0);
            }
        });
        nextPetButton.addActionListener(event -> {
            if ((long) (petPage + 1) * PetService.PAGE_SIZE < totalPets && selectedClient != null) {
                petPage++;
                loadPets(selectedClient, petPage, 0);
            }
        });

        updateActionState();
    }

    /** Loads the module on entry and refreshes it when the user returns. */
    public void activate() {
        if (!clientLoading) {
            loadClients(selectedClient == null ? 0 : selectedClient.clientId());
        }
    }

    Client selectedClient() {
        return clientLoading ? null : selectedClient;
    }

    Pet selectedPet() {
        return clientLoading || petLoading ? null : selectedPet;
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(0, 10));
        toolbar.setOpaque(false);
        JLabel intro = new JLabel("Find a client by name, contact number, or pet name.");
        intro.setFont(Theme.bodyFont(13));
        intro.setForeground(Theme.MUTED_TEXT);
        toolbar.add(intro, BorderLayout.NORTH);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setOpaque(false);
        searchField.setFont(Theme.bodyFont(13));
        searchField.putClientProperty("JTextField.placeholderText", "Search clients or pets");
        searchField.setPreferredSize(new Dimension(300, 38));
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        searchBar.add(searchField);
        searchBar.add(searchButton);
        searchBar.add(addClientButton);
        searchBar.add(loadStatus);
        loadStatus.setFont(Theme.bodyFont(12));
        loadStatus.setForeground(Theme.MUTED_TEXT);
        toolbar.add(searchBar, BorderLayout.CENTER);
        return toolbar;
    }

    private JSplitPane createMasterDetail() {
        JPanel clients = createClientMaster();
        JPanel pets = createPetDetail();
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, clients, pets);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setDividerSize(8);
        splitPane.setResizeWeight(0.47);
        splitPane.setContinuousLayout(true);
        new com.petpal.ui.util.Breakpoints(this, size -> { splitPane.setOrientation(size == com.petpal.ui.util.Breakpoints.Size.COMPACT ? JSplitPane.VERTICAL_SPLIT : JSplitPane.HORIZONTAL_SPLIT); splitPane.setDividerLocation(0.5); });
        return splitPane;
    }

    private JPanel createClientMaster() {
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(0, 12));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Clients");
        title.setFont(Theme.headingFont(16));
        title.setForeground(Theme.PRIMARY_TEXT);
        header.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(editClientButton);
        actions.add(deleteClientButton);
        header.add(actions, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(clientTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        pageStatus.setFont(Theme.bodyFont(12));
        pageStatus.setForeground(Theme.MUTED_TEXT);
        footer.add(pageStatus, BorderLayout.CENTER);
        JPanel pageButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        pageButtons.setOpaque(false);
        pageButtons.add(previousButton);
        pageButtons.add(nextButton);
        footer.add(pageButtons, BorderLayout.EAST);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createPetDetail() {
        JPanel panel = cardPanel();
        panel.setLayout(new BorderLayout(0, 12));
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        JLabel title = new JLabel("Pets");
        title.setFont(Theme.headingFont(16));
        title.setForeground(Theme.PRIMARY_TEXT);
        header.add(title, BorderLayout.NORTH);

        JPanel selectedClient = new JPanel(new BorderLayout(0, 3));
        selectedClient.setOpaque(false);
        selectedClientName.setFont(Theme.headingFont(13));
        selectedClientName.setForeground(Theme.PRIMARY_TEXT);
        selectedClientContact.setFont(Theme.bodyFont(12));
        selectedClientContact.setForeground(Theme.MUTED_TEXT);
        selectedClient.add(selectedClientName, BorderLayout.NORTH);
        selectedClient.add(selectedClientContact, BorderLayout.CENTER);
        header.add(selectedClient, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.setOpaque(false);
        actions.add(addPetButton);
        actions.add(editPetButton);
        actions.add(deletePetButton);
        header.add(actions, BorderLayout.SOUTH);
        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(petTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        petPageStatus.setFont(Theme.bodyFont(12));
        petPageStatus.setForeground(Theme.MUTED_TEXT);
        footer.add(petPageStatus, BorderLayout.CENTER);
        JPanel pageButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        pageButtons.setOpaque(false);
        pageButtons.add(previousPetButton);
        pageButtons.add(nextPetButton);
        footer.add(pageButtons, BorderLayout.EAST);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private void searchClients() {
        currentQuery = searchField.getText().trim();
        currentPage = 0;
        loadClients(0);
    }

    private void loadClients(int preferredClientId) {
        setClientLoading(true);
        loadStatus.setText("Loading clients...");
        new SwingWorker<Page<Client>, Void>() {
            @Override
            protected Page<Client> doInBackground() throws Exception {
                return clientService.search(currentQuery, currentPage);
            }

            @Override
            protected void done() {
                try {
                    Page<Client> result = get();
                    if (result.items().isEmpty() && currentPage > 0) {
                        currentPage--;
                        setClientLoading(false);
                        loadClients(preferredClientId);
                        return;
                    }
                    totalClients = result.totalCount();
                    suppressClientSelection = true;
                    clientTableModel.setClients(result.items());
                    clientTable.clearSelection();
                    selectedClient = null;
                    updatePagination();

                    Client toSelect = findClient(result.items(), preferredClientId);
                    if (toSelect == null && !result.items().isEmpty()) {
                        toSelect = result.items().get(0);
                    }
                    if (toSelect != null) {
                        int index = result.items().indexOf(toSelect);
                        clientTable.setRowSelectionInterval(index, index);
                    }
                    suppressClientSelection = false;
                    if (toSelect == null) {
                        clearPetDetails();
                    } else {
                        selectClient(toSelect);
                    }
                    loadStatus.setText(result.totalCount() == 0 ? "No clients found" : " ");
                    setClientLoading(false);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    handleLoadFailure("Loading clients was interrupted.", exception);
                    setClientLoading(false);
                } catch (ExecutionException exception) {
                    handleLoadFailure("Could not load client records.", exception.getCause());
                    setClientLoading(false);
                }
            }
        }.execute();
    }

    private void loadPets(Client client, int pageNumber, int preferredPetId) {
        petPage = pageNumber;
        int requestedPage = pageNumber;
        long version = ++petLoadVersion;
        petTableModel.setPets(List.of());
        petPageStatus.setText("Loading pets...");
        selectedPet = null;
        petLoading = true;
        updateActionState();
        Runnable query = () -> queryPets(client, requestedPage, preferredPetId, version);
        if (petQueryRunning) {
            queuedPetQuery = query;
        } else {
            query.run();
        }
    }

    private void queryPets(Client client, int requestedPage, int preferredPetId, long version) {
        petQueryRunning = true;
        new SwingWorker<Page<Pet>, Void>() {
            @Override
            protected Page<Pet> doInBackground() throws Exception {
                return petService.findByClient(client.clientId(), requestedPage);
            }

            @Override
            protected void done() {
                if (!isDisplayable() || version != petLoadVersion || selectedClient == null
                        || selectedClient.clientId() != client.clientId()) {
                    finishPetQuery();
                    return;
                }
                try {
                    Page<Pet> result = get();
                    if (result.items().isEmpty() && requestedPage > 0) {
                        petPage = requestedPage - 1;
                        petLoading = false;
                        updateActionState();
                        loadPets(client, petPage, preferredPetId);
                        return;
                    }
                    List<Pet> pets = result.items();
                    totalPets = result.totalCount();
                    suppressPetSelection = true;
                    petTableModel.setPets(pets);
                    petTable.clearSelection();
                    selectedPet = null;
                    suppressPetSelection = false;
                    Pet toSelect = findPet(pets, preferredPetId);
                    if (toSelect == null && !pets.isEmpty()) {
                        toSelect = pets.get(0);
                    }
                    if (toSelect != null) {
                        int index = pets.indexOf(toSelect);
                        petTable.setRowSelectionInterval(index, index);
                        selectedPet = toSelect;
                    }
                    updatePetPagination();
                    petLoading = false;
                    updateActionState();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    petLoading = false;
                    petPageStatus.setText("Could not load pets");
                    updateActionState();
                    handleLoadFailure("Loading pets was interrupted.", exception);
                } catch (ExecutionException exception) {
                    petLoading = false;
                    petPageStatus.setText("Could not load pets");
                    updateActionState();
                    handleLoadFailure("Could not load this client's pets.", exception.getCause());
                } finally {
                    finishPetQuery();
                }
            }
        }.execute();
    }

    private void finishPetQuery() {
        petQueryRunning = false;
        Runnable nextQuery = queuedPetQuery;
        queuedPetQuery = null;
        if (nextQuery != null && isDisplayable()) {
            nextQuery.run();
        }
    }

    private void onClientSelectionChanged(ListSelectionEvent event) {
        if (suppressClientSelection || event.getValueIsAdjusting()) {
            return;
        }
        int row = clientTable.getSelectedRow();
        if (row < 0 || row >= clientTableModel.getRowCount()) {
            selectedClient = null;
            clearPetDetails();
            return;
        }
        selectClient(clientTableModel.getClientAt(row));
    }

    private void selectClient(Client client) {
        selectedClient = client;
        selectedClientName.setText(client.fullName());
        selectedClientContact.setText("Contact: " + client.contactNumber());
        selectedPet = null;
        updateActionState();
        petPage = 0;
        totalPets = 0;
        loadPets(client, 0, 0);
    }

    private void onPetSelectionChanged(ListSelectionEvent event) {
        if (suppressPetSelection || event.getValueIsAdjusting()) {
            return;
        }
        int row = petTable.getSelectedRow();
        selectedPet = row < 0 || row >= petTableModel.getRowCount()
                ? null : petTableModel.getPetAt(row);
        updateActionState();
    }

    private void openClientDialog(Client client) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        ClientFormDialog dialog = new ClientFormDialog(owner, clientService, client, savedClient -> {
            searchField.setText(savedClient.fullName());
            currentQuery = savedClient.fullName();
            currentPage = 0;
            loadClients(savedClient.clientId());
        });
        dialog.setVisible(true);
    }

    private void openPetDialog(Pet pet) {
        if (selectedClient == null) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        PetFormDialog dialog = new PetFormDialog(owner, petService, selectedClient.clientId(), pet,
                savedPet -> loadPets(selectedClient, petPage, savedPet.petId()));
        dialog.setVisible(true);
    }

    private void deleteSelectedClient() {
        if (selectedClient == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete " + selectedClient.fullName() + "? This cannot be undone.",
                "Delete client",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        int clientId = selectedClient.clientId();
        setClientLoading(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                clientService.delete(clientId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ClientsPetsPanel.this, "Client deleted.",
                            "Client removed", JOptionPane.INFORMATION_MESSAGE);
                    loadClients(0);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    handleDeleteFailure("Deleting the client was interrupted.", exception);
                    setClientLoading(false);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof SQLException sqlException
                            && sqlException.getSQLState() != null
                            && sqlException.getSQLState().startsWith("23")) {
                        handleDeleteFailure("This client has linked pet or vaccination records that prevent deletion.", cause);
                    } else {
                        handleDeleteFailure("Could not delete this client. Check the database connection and try again.", cause);
                    }
                    setClientLoading(false);
                }
            }
        }.execute();
    }

    private void deleteSelectedPet() {
        if (selectedClient == null || selectedPet == null) {
            return;
        }
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete " + selectedPet.petName() + "? Vaccination history may prevent deletion.",
                "Delete pet",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        int clientId = selectedClient.clientId();
        int petId = selectedPet.petId();
        long selectionVersion = petLoadVersion;
        petLoading = true;
        updateActionState();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                petService.delete(clientId, petId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ClientsPetsPanel.this, "Pet deleted.",
                            "Pet removed", JOptionPane.INFORMATION_MESSAGE);
                    if (selectedClient != null && selectedClient.clientId() == clientId) {
                        petLoading = false;
                        loadPets(selectedClient, petPage, 0);
                    } else if (petLoadVersion == selectionVersion) {
                        petLoading = false;
                        updateActionState();
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    handleDeleteFailure("Deleting the pet was interrupted.", exception);
                    finishPetDeleteState(selectionVersion);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    if (cause instanceof SQLException sqlException
                            && sqlException.getSQLState() != null
                            && sqlException.getSQLState().startsWith("23")) {
                        handleDeleteFailure("This pet has linked vaccination history and cannot be deleted.", cause);
                    } else {
                        handleDeleteFailure("Could not delete this pet. Check the database connection and try again.", cause);
                    }
                    finishPetDeleteState(selectionVersion);
                }
            }
        }.execute();
    }

    private void handleLoadFailure(String message, Throwable cause) {
        AppLogger.log(Level.SEVERE, message, cause);
        loadStatus.setText("Could not load records");
        JOptionPane.showMessageDialog(this, message + " Check MySQL and config.properties.",
                "Records unavailable", JOptionPane.ERROR_MESSAGE);
    }

    private void handleDeleteFailure(String message, Throwable cause) {
        AppLogger.log(Level.SEVERE, message, cause);
        JOptionPane.showMessageDialog(this, message, "Delete failed", JOptionPane.ERROR_MESSAGE);
    }

    private void setClientLoading(boolean loading) {
        clientLoading = loading;
        searchField.setEnabled(!loading);
        searchButton.setEnabled(!loading);
        clientTable.setEnabled(!loading);
        previousButton.setEnabled(!loading && currentPage > 0);
        nextButton.setEnabled(!loading && (long) (currentPage + 1) * ClientService.PAGE_SIZE < totalClients);
        addClientButton.setEnabled(!loading);
        updateActionState();
    }

    private void updateActionState() {
        editClientButton.setEnabled(!clientLoading && selectedClient != null);
        deleteClientButton.setEnabled(!clientLoading && selectedClient != null);
        addPetButton.setEnabled(!clientLoading && !petLoading && selectedClient != null);
        editPetButton.setEnabled(!clientLoading && !petLoading && selectedPet != null);
        deletePetButton.setEnabled(!clientLoading && !petLoading && selectedPet != null);
        previousPetButton.setEnabled(!clientLoading && !petLoading && selectedClient != null && petPage > 0);
        nextPetButton.setEnabled(!clientLoading && !petLoading && selectedClient != null
                && (long) (petPage + 1) * PetService.PAGE_SIZE < totalPets);
    }

    private void finishPetDeleteState(long selectionVersion) {
        if (petLoadVersion == selectionVersion) {
            petLoading = false;
            updateActionState();
        }
    }

    private void updatePagination() {
        long pageCount = totalClients == 0 ? 0
                : (totalClients + ClientService.PAGE_SIZE - 1) / ClientService.PAGE_SIZE;
        pageStatus.setText("Page " + (totalClients == 0 ? 0 : currentPage + 1) + " of " + pageCount
                + " | " + totalClients + (totalClients == 1 ? " client" : " clients"));
        previousButton.setEnabled(currentPage > 0);
        nextButton.setEnabled((long) (currentPage + 1) * ClientService.PAGE_SIZE < totalClients);
    }

    private void updatePetPagination() {
        long pageCount = totalPets == 0 ? 0
                : (totalPets + PetService.PAGE_SIZE - 1) / PetService.PAGE_SIZE;
        petPageStatus.setText("Page " + (totalPets == 0 ? 0 : petPage + 1) + " of " + pageCount
                + " | " + totalPets + (totalPets == 1 ? " pet" : " pets"));
        previousPetButton.setEnabled(selectedClient != null && petPage > 0);
        nextPetButton.setEnabled(selectedClient != null
                && (long) (petPage + 1) * PetService.PAGE_SIZE < totalPets);
    }

    private void clearPetDetails() {
        ++petLoadVersion;
        queuedPetQuery = null;
        petLoading = false;
        selectedClientName.setText("Select a client");
        selectedClientContact.setText(" ");
        selectedPet = null;
        petPage = 0;
        totalPets = 0;
        petPageStatus.setText("Page 0 of 0 | 0 pets");
        suppressPetSelection = true;
        petTableModel.setPets(List.of());
        petTable.clearSelection();
        suppressPetSelection = false;
        updateActionState();
    }

    private Client findClient(List<Client> clients, int clientId) {
        return clients.stream().filter(client -> client.clientId() == clientId).findFirst().orElse(null);
    }

    private Pet findPet(List<Pet> pets, int petId) {
        return pets.stream().filter(pet -> pet.petId() == petId).findFirst().orElse(null);
    }

    private JPanel cardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(16, 16, 14, 16)
        ));
        return panel;
    }

    private static JButton button(String text, boolean primary) {
        JButton button = new JButton(text);
        button.setFont(primary ? Theme.headingFont(12) : Theme.bodyFont(12));
        button.putClientProperty("JButton.buttonType", "roundRect");
        if (primary) {
            button.setBackground(Theme.PRIMARY);
            button.setForeground(Color.WHITE);
        }
        return button;
    }

    static JTable createTable(AbstractTableModel model) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setRowHeight(30);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.BORDER);
        table.setSelectionBackground(Theme.TABLE_SELECTION);
        table.setSelectionForeground(Theme.PRIMARY_TEXT);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                            boolean focused, int row, int column) {
                Component component = super.getTableCellRendererComponent(
                        source, value, selected, focused, row, column);
                if (!selected) {
                    component.setBackground(row % 2 == 0 ? Theme.SURFACE : Theme.TABLE_ALTERNATE);
                    component.setForeground(Theme.PRIMARY_TEXT);
                }
                setBorder(new EmptyBorder(0, 9, 0, 9));
                return component;
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setFont(Theme.headingFont(12));
        header.setForeground(Theme.MUTED_TEXT);
        return table;
    }

    private final class ClientTableModel extends AbstractTableModel {
        private final String[] columns = {"Client", "Contact"};
        private List<Client> clients = new ArrayList<>();

        @Override
        public int getRowCount() {
            return clients.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Client client = clients.get(rowIndex);
            return columnIndex == 0 ? client.fullName() : client.contactNumber();
        }

        private Client getClientAt(int row) {
            return clients.get(row);
        }

        private void setClients(List<Client> clients) {
            this.clients = List.copyOf(clients);
            fireTableDataChanged();
        }
    }

    private final class PetTableModel extends AbstractTableModel {
        private final String[] columns = {"Pet", "Species", "Breed", "Sex"};
        private List<Pet> pets = new ArrayList<>();

        @Override
        public int getRowCount() {
            return pets.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Pet pet = pets.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> pet.petName();
                case 1 -> pet.species();
                case 2 -> pet.breed();
                case 3 -> pet.sex().displayName();
                default -> "";
            };
        }

        private Pet getPetAt(int row) {
            return pets.get(row);
        }

        private void setPets(List<Pet> pets) {
            this.pets = List.copyOf(pets);
            fireTableDataChanged();
        }
    }
}
