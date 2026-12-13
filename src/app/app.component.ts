import { Component, OnInit } from '@angular/core';
import { ApiService } from './services/api.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent implements OnInit {
  connectionStatus = 'Checking connection...';
  backendMessage = '';
  serverTime = '';
  isConnected = false;

  inputText = '';
  postReply = '';

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.testGetConnection();
  }

  testGetConnection() {
    this.apiService.pingBackend().subscribe(
      (res) => {
        this.isConnected = true;
        this.connectionStatus = res.status;
        this.backendMessage = res.message;
        this.serverTime = res.serverTime;
      },
      (err) => {
        this.isConnected = false;
        this.connectionStatus = 'DISCONNECTED';
        this.backendMessage = 'Cannot connect to Spring Boot (port 8080). Check if STS is running.';
        console.error(err);
      }
    );
  }

  testPostConnection() {
    if (!this.inputText.trim()) return;

    this.apiService.sendEcho(this.inputText).subscribe(
      (res) => {
        this.postReply = res.reply;
      },
      (err) => {
        this.postReply = 'POST failed. Check console for errors.';
        console.error(err);
      }
    );
  }
}
