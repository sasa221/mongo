package com.example;

import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Very simple, step-by-step demo (no menus, no dynamic input).
 * Runs all required tasks in order and prints the results.
 */
public final class MongoTasks {
    public static void main(String[] args) {
        String uri = Optional.ofNullable(System.getenv("MONGODB_URI"))
                .orElse("mongodb://localhost:27017");

        try (MongoClient client = MongoClients.create(uri)) {
            MongoDatabase db = client.getDatabase("mongo_task_db");
            MongoCollection<Document> people = db.getCollection("people");
            MongoCollection<Document> orders = db.getCollection("orders");

            // 1) start clean
            people.drop();
            orders.drop();

            // 2) insert data (3 docs each)
            people.insertMany(List.of(
                    new Document("_id", 1).append("name", "Saleh"),
                    new Document("_id", 2).append("name", "Samy"),
                    new Document("_id", 3).append("name", "Zyad")
            ));
            orders.insertMany(List.of(
                    new Document("_id", 1).append("personId", 1).append("item", "Book").append("qty", 1),
                    new Document("_id", 2).append("personId", 1).append("item", "Pen").append("qty", 3),
                    new Document("_id", 3).append("personId", 2).append("item", "Laptop").append("qty", 1)
            ));

            // 3) delete one doc from each
            people.deleteOne(Filters.eq("_id", 3));
            orders.deleteOne(Filters.eq("_id", 3));

            // 4) add Score array to docs (at least two docs each)
            people.updateMany(Filters.in("_id", Arrays.asList(1, 2)), Updates.set("Score", Arrays.asList(1, 2, 3)));
            orders.updateMany(Filters.in("_id", Arrays.asList(1, 2)), Updates.set("Score", Arrays.asList(1, 2, 3)));

            // 5) conditional: if _id=1 set third element to 5, else set fourth to 6
            people.updateOne(Filters.eq("_id", 1), Updates.set("Score.2", 5));
            people.updateMany(Filters.ne("_id", 1), Updates.set("Score.3", 6));
            orders.updateOne(Filters.eq("_id", 1), Updates.set("Score.2", 5));
            orders.updateMany(Filters.ne("_id", 1), Updates.set("Score.3", 6));

            // 6) multiply every Score element by 20 (pipeline update)
            Document map = new Document("$map",
                    new Document("input", "$Score")
                            .append("as", "s")
                            .append("in", new Document("$multiply", Arrays.asList("$$s", 20))));
            List<Document> pipe = List.of(new Document("$set", new Document("Score", map)));
            people.updateMany(new Document(), pipe);
            orders.updateMany(new Document(), pipe);

            // 7) print collections
            System.out.println("--- People after updates ---");
            printAll(people);
            System.out.println("--- Orders after updates ---");
            printAll(orders);

            // 8) one-to-many: lookup orders for each person
            System.out.println("--- People with their orders (lookup) ---");
            showPeopleWithOrders(people);
        }
    }

    private static void printAll(MongoCollection<Document> col) {
        for (Document d : col.find()) {
            System.out.println(d.toJson());
        }
    }

    private static void showPeopleWithOrders(MongoCollection<Document> people) {
        AggregateIterable<Document> res = people.aggregate(List.of(
                Aggregates.lookup("orders", "_id", "personId", "orders")
        ));
        for (Document d : res) {
            System.out.println(d.toJson());
        }
    }
}
