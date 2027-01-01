# CCP_DSA_Final_Project_-Campus-Navigation-and-Assistance-System-
# Campus Navigation and Assistance System

## Project Overview

The **Campus Navigation and Assistance System** is a Java-based application developed to help students, faculty members, visitors, and other users navigate a university campus easily.

The system provides an interactive campus map, helps users find locations, calculates the shortest route between destinations, and provides emergency navigation. It uses Data Structures and Algorithms to make campus navigation more organized and efficient.

## Objectives

- To provide an easy-to-use campus navigation system.
- To display campus locations and connecting roads.
- To find the shortest path between two locations.
- To help users locate important campus facilities.
- To support emergency navigation.
- To demonstrate the practical implementation of Data Structures and Algorithms.

## Technologies Used

- **Programming Language:** Java
- **Development Environment:** Visual Studio Code (VS Code)
- **GUI:** Java Swing and AWT
- **Data Structures:** Graph, ArrayList, Linked Queue
- **Algorithms:** Dijkstra's Algorithm, Breadth-First Search (BFS), Linear Search, Bubble Sort

## Main Features

1. **Interactive Campus Map:** Displays campus locations and connecting roads.
2. **Location Search:** Allows users to search for campus locations by name or category.
3. **Shortest Path Navigation:** Uses Dijkstra's Algorithm to find the shortest available route.
4. **BFS Traversal:** Uses Breadth-First Search to explore reachable campus locations.
5. **Emergency Navigation:** Helps locate the nearest reachable emergency destination.
6. **Road Management:** Supports blocking and reopening roads.
7. **Navigation History:** Stores navigation records and allows users to view previous routes.
8. **Walking Animation:** Displays an animated walker along the selected route.
9. **Zoom and Map Movement:** Allows users to zoom and move around the campus map.

## Data Structures and Algorithms

### 1. Graph
The campus road network is represented using a weighted, undirected graph with an adjacency-list representation. The project contains 38 vertices and 42 road connections.

### 2. Dijkstra's Algorithm
Used to calculate the shortest route between two campus locations based on road distances.

### 3. Breadth-First Search (BFS)
Used to explore reachable locations in the campus graph.

### 4. Linear Search
Used to search campus locations by name or category.

### 5. Bubble Sort
Used to arrange campus location names in alphabetical order.

### 6. Linked Queue
A custom generic linked queue is used to manage help-desk requests and support BFS traversal.

### 7. ArrayList
Used to store campus locations, roads, adjacency lists, search results, and navigation history.

## Project Structure

The project is organized into the following main classes and packages:

- **Main.java** – Application entry point.
- **App.java** – Handles application startup and interface flow.

### ds Package
- **CampusData.java** – Contains campus location and road data.
- **CampusGraph.java** – Implements graph operations, Dijkstra's Algorithm, and BFS.
- **HelpDeskQueue.java** – Implements the linked queue.
- **NavigationHistory.java** – Manages previous navigation records.
- **SearchSort.java** – Implements linear search and bubble sort.
- **Location.java** – Represents campus locations.
- **Road.java** – Represents road connections.
- **RoadLine.java** – Handles road-line information.
- **Category.java** – Defines location categories.

### screens Package
- **NavigatorScreen.java** – Provides the main navigation interface.
- **MapCanvas.java** – Handles the campus map display.
- **MapRenderer.java** – Renders map elements.
- **Walker.java** – Handles the walking animation.
- **Icons.java** – Manages interface icons.
- **Anim.java** – Supports animation functionality.

## How to Run the Project

### Requirements
- Java Development Kit (JDK) installed.
- Visual Studio Code installed.
- Extension Pack for Java installed in VS Code.

### Steps

1. Extract the project ZIP file.
2. Open Visual Studio Code.
3. Select **File → Open Folder**.
4. Select the extracted project folder.
5. Make sure the Java Extension Pack is installed.
6. Locate `Main.java` in the project.
7. Open `Main.java`.
8. Click the **Run** option above the `main()` method.
9. Wait for the application window to open.

## Application Working

1. The user starts the application.
2. The navigation interface is displayed.
3. The user selects or searches for a campus location.
4. The user selects a destination.
5. The system calculates the shortest available route.
6. The selected route is displayed on the campus map.
7. The user can view navigation history or use emergency navigation when required.

## Conclusion

The Campus Navigation and Assistance System demonstrates how Data Structures and Algorithms can solve a real-world navigation problem. By combining graph representation, Dijkstra's Algorithm, BFS, searching, sorting, and queue operations, the application provides an organized way to navigate a university campus.

The project also provides practical experience in Java programming, object-oriented design, and graphical user interface development.

## Course Information

- **Project Title:** Campus Navigation and Assistance System
- **Course:** Data Structures and Algorithms
- **Programming Language:** Java
- **Development Environment:** Visual Studio Code
- **Project Type:** DSA Final Project
