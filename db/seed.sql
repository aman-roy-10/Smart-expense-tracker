INSERT INTO users(name) VALUES ('Demo User');
INSERT INTO categories(name) VALUES ('Food'),('Transport'),('Rent'),('Entertainment'),('Health');
INSERT INTO expenses(user_id, category_id, amount, spent_on, description) VALUES
 (1,1,250.00,CURRENT_DATE - 3,'Lunch with friends'),
 (1,1,120.50,CURRENT_DATE - 10,'Groceries'),
 (1,2,80.00,CURRENT_DATE - 5,'Metro card recharge'),
 (1,3,9000.00,CURRENT_DATE - 20,'Monthly rent'),
 (1,4,399.00,CURRENT_DATE - 15,'Streaming subscription'),
 (1,5,450.00,CURRENT_DATE - 40,'Pharmacy'),
 (1,1,300.00,CURRENT_DATE - 45,'Dinner out');
