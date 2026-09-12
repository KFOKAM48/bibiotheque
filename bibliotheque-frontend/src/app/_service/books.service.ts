import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Books } from '../_model/books';

@Injectable({
  providedIn: 'root'
})
export class BooksService {

  private baseURL = `${environment.apiUrl}admin/books`;

  constructor(private httpClient: HttpClient) { }

  getBooksList(): Observable<Books[]> {
    return this.httpClient.get<Books[]>(`${this.baseURL}`);
  }

  createBook(book: Books): Observable<Books> {
    return this.httpClient.post<Books>(`${this.baseURL}`, book);
  }

  getBookById(bookId: number): Observable<Books> {
    return this.httpClient.get<Books>(`${this.baseURL}/${bookId}`);
  }

  updateBook(bookId: number, book: Books): Observable<Books> {
    return this.httpClient.put<Books>(`${this.baseURL}/${bookId}`, book);
  }

  deleteBook(bookId: number): Observable<{ deleted: boolean }> {
    return this.httpClient.delete<{ deleted: boolean }>(`${this.baseURL}/${bookId}`);
  }
}
