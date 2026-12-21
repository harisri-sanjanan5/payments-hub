-- Synthetic Aurenor Bank customer accounts for local development and demos.
-- Every name and number is fictional. Do not add real customer data to this repository.

insert into account (account_number, holder_name, status, currency) values
    ('4001002001', 'Brightwater Orchard Supply Co',  'ACTIVE',  'USD'),
    ('4001002002', 'Kestrel Ridge Freight LLC',       'ACTIVE',  'USD'),
    ('4001002003', 'Marlow & Pike Architects LLP',    'ACTIVE',  'USD'),
    ('4001002004', 'Saltmarsh Veterinary Partners',   'ACTIVE',  'USD'),
    ('4001002005', 'Ironleaf Robotics Inc',           'ACTIVE',  'USD'),
    ('4001002006', 'Quillon Specialty Foods Corp',    'ACTIVE',  'USD'),
    ('4001002007', 'Tern Harbor Charter Schools',     'ACTIVE',  'USD'),
    ('4001002008', 'Calloway Fern Dental Group',      'ACTIVE',  'USD'),
    ('4001002999', 'Former Customer Holdings',        'CLOSED',  'USD'),
    ('4001003000', 'Frozen Account Trading',          'BLOCKED', 'USD'),
    ('5009001001', 'Aurenor Bank Payroll Clearing',   'ACTIVE',  'USD'),
    ('7001004001', 'Ironleaf Robotics Inc EUR',       'ACTIVE',  'EUR');
