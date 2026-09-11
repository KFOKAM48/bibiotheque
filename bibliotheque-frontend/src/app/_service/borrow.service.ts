import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Borrow } from '../_model/borrow';

@Injectable({
  providedIn: 'root'
})
export class BorrowService {

  private baseURL = "http://localhost:8080/borrow";

  constructor(private httpClient: HttpClient) { }

  getBorrowList(): Observable<Borrow[]> {
    return this.httpClient.get<Borrow[]>(`${this.baseURL}`);
  }

  // POST /borrow répond en text/plain (le contrôleur renvoie une String, pas un objet).
  // Sans responseType, HttpClient tente un JSON.parse sur cette phrase, échoue, et
  // livre un succès HTTP 200 dans le canal d'erreur : l'emprunt est bien enregistré
  // mais l'écran affiche « Emprunt impossible ».
  borrowBook(borrow: Borrow): Observable<string> {
    return this.httpClient.post(`${this.baseURL}`, borrow, { responseType: 'text' });
  }

  returnBook(borrow: Borrow): Observable<Object> {
    return this.httpClient.put(`${this.baseURL}`, borrow);
  }

  getBooksBorrowedByUser(userId: number): Observable<Borrow[]> {
    return this.httpClient.get<Borrow[]>(`${this.baseURL}/user/${userId}`);
  }

  getBookBorrowHistory(bookId: number): Observable<Borrow[]> {
    return this.httpClient.get<Borrow[]>(`${this.baseURL}/book/${bookId}`);
  }
}
