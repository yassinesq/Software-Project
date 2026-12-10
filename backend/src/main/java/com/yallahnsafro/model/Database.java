package com.yallahnsafro.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything stored in data/db.json. The file looks like this:
 *
 * {
 *   "note":    "where the fares come from",
 *   "users":   [ ...one User per account... ],
 *   "flights": [ ...one FlightRoute per route... ]
 * }
 */
public class Database {

    private String note;
    private List<User> users = new ArrayList<>();
    private List<FlightRoute> flights = new ArrayList<>();

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public List<User> getUsers() { return users; }
    public void setUsers(List<User> users) { this.users = users; }

    public List<FlightRoute> getFlights() { return flights; }
    public void setFlights(List<FlightRoute> flights) { this.flights = flights; }
}
