export const environment = {
  production: true,
  api: {
    baseUrl: 'http://localhost:9091',
    auth: 'http://localhost:9091/authenticate',
    books: 'http://localhost:9091/admin/books',
    users: 'http://localhost:9091/admin/users',
    borrow: 'http://localhost:9091/borrow',
    reservations: 'http://localhost:9091/api/reservations'
  }
};
